package com.zhiron.maas.ai.service.strategy;

import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import com.zhiron.maas.ai.entity.AiModelConfig;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * 模型策略接口 — 所有AI模型实现此接口
 */
public interface ModelStrategy {

    /**
     * 获取模型类型标识
     */
    String getModelType();

    /**
     * 调用AI模型（同步）
     *
     * @param request 用户请求
     * @param config  模型配置
     * @return AI响应
     */
    ChatResponse chat(ChatRequest request, AiModelConfig config);

    /**
     * 流式调用AI模型 — 默认实现回退到同步chat然后分块发送
     */
    default void streamChat(ChatRequest request, AiModelConfig config,
                             Consumer<String> chunkConsumer,
                             Consumer<ChatResponse> onComplete,
                             Consumer<String> onError) {
        ChatResponse response = chat(request, config);
        if (response.getSuccess()) {
            String content = response.getContent();
            if (content != null) {
                int chunkSize = 10;
                for (int i = 0; i < content.length(); i += chunkSize) {
                    int end = Math.min(i + chunkSize, content.length());
                    chunkConsumer.accept(content.substring(i, end));
                }
            }
            onComplete.accept(response);
        } else {
            onError.accept(response.getErrorMsg());
        }
    }
}
