package com.zhiron.maas.ai.component;

import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import com.zhiron.maas.ai.entity.AiCallLog;
import com.zhiron.maas.ai.mapper.AiCallLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 异步日志记录器 — 不阻塞主流程
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AsyncLogRecorder {

    private final AiCallLogMapper callLogMapper;

    @Async("asyncLogExecutor")
    public void record(ChatRequest request, ChatResponse response) {
        try {
            AiCallLog callLog = new AiCallLog();
            callLog.setRequestId(response.getRequestId());
            callLog.setModelType(response.getModelType());
            callLog.setModelName(response.getModelName());
            callLog.setPrompt(request.getPrompt());
            callLog.setResponse(response.getContent());
            callLog.setPromptTokens(response.getPromptTokens() != null ? response.getPromptTokens() : 0);
            callLog.setCompletionTokens(response.getCompletionTokens() != null ? response.getCompletionTokens() : 0);
            callLog.setTotalTokens(response.getTotalTokens() != null ? response.getTotalTokens() : 0);
            callLog.setCostAmount(calculateCost(response));
            callLog.setDurationMs(response.getDurationMs());
            callLog.setStatus(Boolean.TRUE.equals(response.getSuccess()) ? "1" : "0");
            callLog.setErrorMsg(response.getErrorMsg());
            callLog.setUserId(request.getUserId());
            callLog.setCreateTime(LocalDateTime.now());

            callLogMapper.insert(callLog);
            log.debug("调用日志已记录: {}", response.getRequestId());
        } catch (Exception e) {
            log.error("记录调用日志失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 计算费用（简化版，实际应按各模型定价计算）
     */
    private BigDecimal calculateCost(ChatResponse response) {
        if (response.getTotalTokens() == null) {
            return BigDecimal.ZERO;
        }
        // 简化: 1 token = 0.0001 元
        return new BigDecimal(response.getTotalTokens()).multiply(new BigDecimal("0.0001"));
    }
}
