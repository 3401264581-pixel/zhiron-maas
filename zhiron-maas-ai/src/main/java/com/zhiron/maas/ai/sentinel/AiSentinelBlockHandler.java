package com.zhiron.maas.ai.sentinel;

import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * Sentinel统一降级处理器
 */
@Slf4j
public class AiSentinelBlockHandler {

    /**
     * Chat接口限流降级
     */
    public static Result<ChatResponse> handleBlock(ChatRequest request, BlockException ex) {
        String resource = ex != null ? ex.getRuleLimitApp() : "unknown";
        log.warn("Sentinel限流触发, 资源: {}, 规则: {}", resource,
                ex != null ? ex.getRule() : "unknown");
        return Result.fail(429, "请求过于频繁，请稍后再试");
    }

    /**
     * 用户维度限流降级
     */
    public static Result<ChatResponse> handleUserBlock(ChatRequest request, BlockException ex) {
        log.warn("用户维度限流触发, 用户ID: {}", request.getUserId());
        return Result.fail(429, "您的请求频率过高，请稍后再试");
    }

    /**
     * 模型维度限流降级
     */
    public static Result<ChatResponse> handleModelBlock(ChatRequest request, BlockException ex) {
        log.warn("模型维度限流触发, 模型类型: {}", request.getModelType());
        return Result.fail(429, "该模型请求量过大，请稍后再试");
    }
}
