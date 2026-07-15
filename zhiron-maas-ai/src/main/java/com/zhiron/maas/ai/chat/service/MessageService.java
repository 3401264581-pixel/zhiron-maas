package com.zhiron.maas.ai.chat.service;

import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;

public interface MessageService {

    /**
     * 保存单条消息
     */
    void saveMessage(Long conversationId, String role, String content, Integer tokens);

    /**
     * 保存对话和双向消息（用户消息+AI回复）
     *
     * @return conversationId
     */
    Long saveConversationAndMessages(ChatRequest request, ChatResponse response);
}
