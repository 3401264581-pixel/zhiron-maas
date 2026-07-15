package com.zhiron.maas.ai.controller;

import com.alibaba.csp.sentinel.Entry;
import com.alibaba.csp.sentinel.SphU;
import com.alibaba.csp.sentinel.Tracer;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import com.zhiron.maas.ai.rbac.annotation.RequiresPermission;
import com.zhiron.maas.ai.sentinel.FlowRuleConfig;
import com.zhiron.maas.ai.service.ChatService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@Slf4j
@RestController
@RequestMapping("/ai/chat")
@RequiredArgsConstructor
@Api(tags = "AI统一调用接口")
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    @RequiresPermission("ai:chat:use")
    @ApiOperation(value = "统一Chat调用", notes = "根据modelType路由到对应AI模型，返回统一响应格式")
    public Result<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        // 注入当前登录用户ID
        request.setUserId(UserContext.getUserId());

        Entry userEntry = null;
        Entry modelEntry = null;
        try {
            // 用户维度限流
            userEntry = SphU.entry(FlowRuleConfig.RES_USER_CHAT);

            // 模型维度限流
            modelEntry = SphU.entry(FlowRuleConfig.RES_MODEL_CHAT);

            // 业务逻辑
            ChatResponse response = chatService.chat(request);
            return Result.success(response);

        } catch (BlockException e) {
            log.warn("Sentinel限流: {}", e.getRule());
            return Result.fail(429, "请求过于频繁，请稍后再试");
        } catch (Exception e) {
            if (userEntry != null) {
                Tracer.trace(e);
            }
            throw e;
        } finally {
            if (modelEntry != null) {
                modelEntry.exit();
            }
            if (userEntry != null) {
                userEntry.exit();
            }
        }
    }
}
