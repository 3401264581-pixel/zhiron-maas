package com.zhiron.maas.ai.controller;

import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.rbac.annotation.RequiresPermission;
import com.zhiron.maas.ai.billing.service.TokenDeductionService;
import com.zhiron.maas.ai.service.ChatService;
import com.zhiron.maas.ai.service.factory.ModelFactory;
import com.zhiron.maas.ai.service.router.ModelRouter;
import com.zhiron.maas.ai.service.strategy.ModelStrategy;
import com.zhiron.maas.ai.sse.SseEmitterManager;
import com.zhiron.maas.ai.sse.SseEventBuilder;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.validation.Valid;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/ai/chat")
@RequiredArgsConstructor
@Api(tags = "AI流式调用接口")
public class StreamChatController {

    private final ChatService chatService;
    private final SseEmitterManager sseEmitterManager;
    private final ModelRouter modelRouter;
    private final ModelFactory modelFactory;
    private final TokenDeductionService tokenDeductionService;
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    @PostMapping("/stream")
    @RequiresPermission("ai:chat:use")
    @ApiOperation(value = "SSE流式Chat", notes = "返回SSE流，逐步输出AI回复")
    public SseEmitter stream(@Valid @RequestBody ChatRequest request) {
        String requestId = UUID.randomUUID().toString().replace("-", "");
        request.setUserId(UserContext.getUserId());

        SseEmitter emitter = sseEmitterManager.create(requestId);

        // 异步执行AI调用
        executorService.submit(() -> {
            long startTime = System.currentTimeMillis();
            try {
                // 发送开始事件
                sseEmitterManager.send(requestId, SseEventBuilder.startEvent(requestId));

                // 前置检查：配额、权限
                tokenDeductionService.checkQuota(request.getUserId(), request.getModelType());

                // 获取模型配置和策略
                AiModelConfig config = modelRouter.getModelConfig(request.getModelType());
                ModelStrategy strategy = modelFactory.getStrategy(request.getModelType());

                // 调用流式策略
                strategy.streamChat(request, config,
                        // chunkConsumer: 增量内容
                        chunk -> {
                            try {
                                sseEmitterManager.send(requestId, SseEventBuilder.chunkEvent(chunk));
                            } catch (Exception e) {
                                log.warn("发送chunk失败: {}", e.getMessage());
                            }
                        },
                        // onComplete: 完成回调
                        response -> {
                            try {
                                response.setModelType(request.getModelType());
                                response.setModelName(config.getModelName());
                                response.setDurationMs(System.currentTimeMillis() - startTime);

                                // 后置处理：计费、日志、历史保存
                                chatService.postProcess(request, response);

                                // 发送完成事件
                                sseEmitterManager.send(requestId, SseEventBuilder.doneEvent(
                                        response.getTotalTokens(),
                                        response.getDurationMs(),
                                        response.getConversationId()));
                                sseEmitterManager.complete(requestId);
                            } catch (Exception e) {
                                log.error("流式完成处理异常: {}", e.getMessage(), e);
                                sseEmitterManager.send(requestId, SseEventBuilder.errorEvent("处理异常: " + e.getMessage()));
                                sseEmitterManager.complete(requestId);
                            }
                        },
                        // onError: 错误回调
                        errorMsg -> {
                            try {
                                sseEmitterManager.send(requestId, SseEventBuilder.errorEvent(errorMsg));
                                sseEmitterManager.complete(requestId);
                            } catch (Exception e) {
                                log.warn("发送error事件失败: {}", e.getMessage());
                                sseEmitterManager.completeWithError(requestId, errorMsg);
                            }
                        }
                );

            } catch (Exception e) {
                log.error("流式调用异常: {}", e.getMessage(), e);
                try {
                    sseEmitterManager.send(requestId, SseEventBuilder.errorEvent(e.getMessage()));
                } catch (Exception ex) {
                    // ignore
                }
                sseEmitterManager.completeWithError(requestId, e.getMessage());
            }
        });

        return emitter;
    }
}
