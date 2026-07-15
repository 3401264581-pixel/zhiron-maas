package com.zhiron.maas.ai.service;

import com.zhiron.maas.ai.billing.service.TokenDeductionService;
import com.zhiron.maas.ai.chat.service.MessageService;
import com.zhiron.maas.ai.component.AsyncLogRecorder;
import com.zhiron.maas.ai.component.TokenStatistician;
import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import com.zhiron.maas.ai.service.router.ModelRouter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final ModelRouter modelRouter;
    private final TokenStatistician tokenStatistician;
    private final AsyncLogRecorder asyncLogRecorder;
    private final TokenDeductionService tokenDeductionService;
    private final MessageService messageService;

    @Override
    public ChatResponse chat(ChatRequest request) {
        // 0. 检查用户配额
        tokenDeductionService.checkQuota(request.getUserId(), request.getModelType());

        // 1. 路由并调用模型
        ChatResponse response = modelRouter.route(request);

        // 2. 后置处理
        postProcess(request, response);

        return response;
    }

    @Override
    public void postProcess(ChatRequest request, ChatResponse response) {
        // 1. 同步统计Token（Redis INCRBY，高并发安全）
        if (response.getTotalTokens() != null && response.getTotalTokens() > 0) {
            tokenStatistician.recordTokens(request.getModelType(), response.getTotalTokens());
            if (request.getUserId() != null) {
                tokenStatistician.recordUserTokens(request.getUserId(), response.getTotalTokens());
            }
        }

        // 2. 计算费用并扣费
        if (response.getSuccess() && response.getTotalTokens() != null && response.getTotalTokens() > 0) {
            BigDecimal cost = tokenDeductionService.calculateCost(request.getModelType(), response.getTotalTokens());
            tokenDeductionService.deduct(request.getUserId(), response);
            log.debug("费用计算: userId={}, modelType={}, tokens={}, cost={}",
                    request.getUserId(), request.getModelType(), response.getTotalTokens(), cost);
        }

        // 3. 异步记录日志（不阻塞主流程）
        asyncLogRecorder.record(request, response);

        // 4. 保存对话历史消息
        try {
            Long conversationId = messageService.saveConversationAndMessages(request, response);
            response.setConversationId(conversationId);
        } catch (Exception e) {
            log.error("保存对话历史失败: {}", e.getMessage(), e);
        }
    }
}
