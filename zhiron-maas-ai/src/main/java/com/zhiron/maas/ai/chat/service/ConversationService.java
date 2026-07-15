package com.zhiron.maas.ai.chat.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.zhiron.maas.ai.chat.dto.ConversationQueryRequest;
import com.zhiron.maas.ai.chat.entity.AiConversation;
import com.zhiron.maas.ai.chat.vo.ConversationVO;
import com.zhiron.maas.ai.chat.vo.MessageVO;

import java.util.List;

public interface ConversationService {

    IPage<ConversationVO> listConversations(ConversationQueryRequest request, Long userId);

    List<MessageVO> getMessages(Long conversationId, Long userId);

    void deleteConversation(Long conversationId, Long userId);

    AiConversation createConversation(Long userId, String modelType, String firstMessage);
}
