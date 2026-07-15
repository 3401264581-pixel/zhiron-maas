package com.zhiron.maas.ai.openai.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.exception.BizException;
import com.zhiron.maas.ai.openai.dto.OpenAiError;
import com.zhiron.maas.ai.openai.dto.OpenAiRequest;
import com.zhiron.maas.ai.openai.dto.OpenAiResponse;
import com.zhiron.maas.ai.openai.dto.OpenAiStreamChunk;
import com.zhiron.maas.ai.openai.service.ModelNameResolver;
import com.zhiron.maas.ai.service.ChatService;
import com.zhiron.maas.ai.service.factory.ModelFactory;
import com.zhiron.maas.ai.service.router.ModelRouter;
import com.zhiron.maas.ai.service.strategy.ModelStrategy;
import com.zhiron.maas.ai.sse.SseEmitterManager;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.servlet.http.HttpServletResponse;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
@Api(tags = "OpenAI兼容接口")
public class OpenAiController {

    private final ChatService chatService;
    private final ModelNameResolver modelNameResolver;
    private final ModelRouter modelRouter;
    private final ModelFactory modelFactory;
    private final SseEmitterManager sseEmitterManager;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    @PostMapping(value = "/chat/completions")
    @ApiOperation(value = "Chat Completions", notes = "兼容OpenAI格式的Chat接口")
    public Object chatCompletions(
            @RequestBody OpenAiRequest request,
            HttpServletResponse response) {

        // 认证已由 ApiKeyAuthFilter 完成，UserContext 已设置
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return ResponseEntity.status(401)
                    .body(OpenAiError.of("Unauthorized", "authentication_error"));
        }

        // 校验参数
        if (request.getModel() == null || request.getModel().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(OpenAiError.of("model is required", "invalid_request_error"));
        }

        if (request.getMessages() == null || request.getMessages().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(OpenAiError.of("messages is required", "invalid_request_error"));
        }

        // 流式输出
        if (Boolean.TRUE.equals(request.getStream())) {
            return handleStreamRequest(request, userId, response);
        }

        // 非流式请求
        try {
            ChatRequest chatRequest = convertRequest(request, userId);
            ChatResponse chatResponse = chatService.chat(chatRequest);
            OpenAiResponse openAiResponse = convertResponse(chatResponse, request.getModel());
            return ResponseEntity.ok(openAiResponse);
        } catch (BizException e) {
            log.error("Chat completions biz error: {}", e.getMessage());
            return ResponseEntity.status(e.getCode() == ResultCode.TOKEN_EXCEEDED.getCode() ? 429 : 400)
                    .body(OpenAiError.of(e.getMessage(), "server_error"));
        } catch (Exception e) {
            log.error("Chat completions error: {}", e.getMessage(), e);
            return ResponseEntity.status(500)
                    .body(OpenAiError.of(e.getMessage(), "server_error"));
        }
    }

    private SseEmitter handleStreamRequest(OpenAiRequest request, Long userId, HttpServletResponse response) {
        String requestId = "chatcmpl-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String modelType = modelNameResolver.resolve(request.getModel());

        // 设置响应头
        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");
        response.setHeader("X-Accel-Buffering", "no");

        // 创建 SseEmitter（超时5分钟）
        SseEmitter emitter = new SseEmitter(300000L);

        // 保存当前线程的 userId（异步任务中需要）
        final Long finalUserId = userId;

        executor.submit(() -> {
            try {
                AiModelConfig config = modelRouter.getModelConfig(modelType);
                ModelStrategy strategy = modelFactory.getStrategy(modelType);

                // 构建 ChatRequest
                ChatRequest chatRequest = buildChatRequest(request, finalUserId, modelType);

                // 发送开始 chunk
                OpenAiStreamChunk startChunk = OpenAiStreamChunk.builder()
                        .id(requestId)
                        .object("chat.completion.chunk")
                        .created(System.currentTimeMillis() / 1000)
                        .model(request.getModel())
                        .choices(java.util.Collections.singletonList(
                                OpenAiStreamChunk.ChunkChoice.builder()
                                        .index(0)
                                        .delta(OpenAiStreamChunk.Delta.builder()
                                                .role("assistant")
                                                .build())
                                        .finishReason(null)
                                        .build()
                        ))
                        .build();
                emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(startChunk)));

                // 真实流式调用
                strategy.streamChat(chatRequest, config,
                        // chunkConsumer - 发送增量内容
                        content -> {
                            try {
                                OpenAiStreamChunk chunk = OpenAiStreamChunk.builder()
                                        .id(requestId)
                                        .object("chat.completion.chunk")
                                        .created(System.currentTimeMillis() / 1000)
                                        .model(request.getModel())
                                        .choices(java.util.Collections.singletonList(
                                                OpenAiStreamChunk.ChunkChoice.builder()
                                                        .index(0)
                                                        .delta(OpenAiStreamChunk.Delta.builder()
                                                                .content(content)
                                                                .build())
                                                        .finishReason(null)
                                                        .build()
                                        ))
                                        .build();
                                emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(chunk)));
                            } catch (Exception e) {
                                log.error("发送SSE chunk失败: {}", e.getMessage());
                            }
                        },
                        // onComplete - 发送完成标记
                        chatResponse -> {
                            try {
                                // 发送 finish_reason=stop chunk
                                OpenAiStreamChunk finishChunk = OpenAiStreamChunk.builder()
                                        .id(requestId)
                                        .object("chat.completion.chunk")
                                        .created(System.currentTimeMillis() / 1000)
                                        .model(request.getModel())
                                        .choices(java.util.Collections.singletonList(
                                                OpenAiStreamChunk.ChunkChoice.builder()
                                                        .index(0)
                                                        .delta(OpenAiStreamChunk.Delta.builder().build())
                                                        .finishReason("stop")
                                                        .build()
                                        ))
                                        .build();
                                emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(finishChunk)));

                                // 发送 [DONE]
                                emitter.send(SseEmitter.event().data("[DONE]"));

                                // 后置处理（计费、日志等）
                                chatResponse.setModelType(modelType);
                                chatRequest.setUserId(finalUserId);
                                chatService.postProcess(chatRequest, chatResponse);

                                emitter.complete();
                            } catch (Exception e) {
                                log.error("发送完成标记失败: {}", e.getMessage());
                                emitter.completeWithError(e);
                            }
                        },
                        // onError - 发送错误
                        error -> {
                            try {
                                OpenAiError errorResponse = OpenAiError.of(error, "server_error");
                                emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(errorResponse)));
                            } catch (Exception ex) {
                                log.error("发送错误SSE失败: {}", ex.getMessage());
                            }
                            emitter.completeWithError(new RuntimeException(error));
                        }
                );
            } catch (Exception e) {
                log.error("流式请求处理失败: {}", e.getMessage(), e);
                try {
                    OpenAiError errorResponse = OpenAiError.of(e.getMessage(), "server_error");
                    emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(errorResponse)));
                } catch (Exception ex) {
                    // ignore
                }
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    private ChatRequest convertRequest(OpenAiRequest request, Long userId) {
        ChatRequest chatRequest = buildChatRequest(request, userId, modelNameResolver.resolve(request.getModel()));
        return chatRequest;
    }

    private ChatRequest buildChatRequest(OpenAiRequest request, Long userId, String modelType) {
        ChatRequest chatRequest = new ChatRequest();
        chatRequest.setModelType(modelType);
        chatRequest.setMaxTokens(request.getMaxTokens());
        chatRequest.setTemperature(request.getTemperature());
        chatRequest.setUserId(userId);

        // 提取用户消息
        if (request.getMessages() != null && !request.getMessages().isEmpty()) {
            StringBuilder userMessage = new StringBuilder();
            StringBuilder systemMessage = new StringBuilder();

            for (OpenAiRequest.Message msg : request.getMessages()) {
                if ("system".equals(msg.getRole())) {
                    systemMessage.append(msg.getContent()).append("\n");
                } else if ("user".equals(msg.getRole())) {
                    userMessage.append(msg.getContent());
                } else if ("assistant".equals(msg.getRole())) {
                    // 处理多轮对话
                    userMessage.append("\n").append(msg.getContent()).append("\n");
                }
            }

            chatRequest.setPrompt(userMessage.toString());
            if (systemMessage.length() > 0) {
                chatRequest.setSystemPrompt(systemMessage.toString().trim());
            }
        }

        return chatRequest;
    }

    private OpenAiResponse convertResponse(ChatResponse chatResponse, String model) {
        return OpenAiResponse.builder()
                .id("chatcmpl-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12))
                .object("chat.completion")
                .created(System.currentTimeMillis() / 1000)
                .model(model)
                .choices(java.util.Collections.singletonList(
                        OpenAiResponse.Choice.builder()
                                .index(0)
                                .message(OpenAiResponse.Message.builder()
                                        .role("assistant")
                                        .content(chatResponse.getContent())
                                        .build())
                                .finishReason("stop")
                                .build()
                ))
                .usage(OpenAiResponse.Usage.builder()
                        .promptTokens(chatResponse.getPromptTokens())
                        .completionTokens(chatResponse.getCompletionTokens())
                        .totalTokens(chatResponse.getTotalTokens())
                        .build())
                .build();
    }
}
