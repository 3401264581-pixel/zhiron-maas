package com.zhiron.maas.ai.chat.service;

import com.zhiron.maas.ai.chat.entity.AiConversation;
import com.zhiron.maas.ai.chat.entity.AiMessage;
import com.zhiron.maas.ai.chat.mapper.AiMessageMapper;
import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final AiMessageMapper messageMapper;
    private final ConversationService conversationService;

    @Override
    @Transactional
    public void saveMessage(Long conversationId, String role, String content, Integer tokens) {
        AiMessage message = new AiMessage();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content);
        message.setTokens(tokens != null ? tokens : 0);
        message.setCreateTime(LocalDateTime.now());
        messageMapper.insert(message);
    }

    @Override
    @Transactional
    public Long saveConversationAndMessages(ChatRequest request, ChatResponse response) {
        Long conversationId = request.getConversationId();

        // 如果没有会话ID，创建新对话
        if (conversationId == null) {
            AiConversation conversation = conversationService.createConversation(
                    request.getUserId(), request.getModelType(), request.getPrompt());
            conversationId = conversation.getId();
            log.debug("新建对话: id={}", conversationId);
        }

        // 保存用户消息
        saveMessage(conversationId, "user", request.getPrompt(), null);

        // 保存AI回复
        if (response.getSuccess() && response.getContent() != null) {
            saveMessage(conversationId, "assistant", response.getContent(),
                    response.getCompletionTokens());
        }

        log.debug("对话消息已保存: conversationId={}", conversationId);
        return conversationId;
    }
}
