package com.zhiron.maas.ai.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiron.maas.ai.chat.dto.ConversationQueryRequest;
import com.zhiron.maas.ai.chat.entity.AiConversation;
import com.zhiron.maas.ai.chat.entity.AiMessage;
import com.zhiron.maas.ai.chat.mapper.AiConversationMapper;
import com.zhiron.maas.ai.chat.mapper.AiMessageMapper;
import com.zhiron.maas.ai.chat.vo.ConversationVO;
import com.zhiron.maas.ai.chat.vo.MessageVO;
import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;

    @Override
    public IPage<ConversationVO> listConversations(ConversationQueryRequest request, Long userId) {
        Page<AiConversation> page = new Page<>(request.getPageNum(), request.getPageSize());

        LambdaQueryWrapper<AiConversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiConversation::getUserId, userId);
        if (request.getKeyword() != null && !request.getKeyword().isEmpty()) {
            wrapper.like(AiConversation::getTitle, request.getKeyword());
        }
        if (request.getModelType() != null && !request.getModelType().isEmpty()) {
            wrapper.eq(AiConversation::getModelType, request.getModelType());
        }
        wrapper.orderByDesc(AiConversation::getUpdateTime);

        Page<AiConversation> result = conversationMapper.selectPage(page, wrapper);

        // 转换为VO
        Page<ConversationVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<ConversationVO> voList = result.getRecords().stream().map(conv -> {
            ConversationVO vo = new ConversationVO();
            vo.setId(conv.getId());
            vo.setTitle(conv.getTitle());
            vo.setModelType(conv.getModelType());
            vo.setCreateTime(conv.getCreateTime());
            vo.setUpdateTime(conv.getUpdateTime());

            // 查询消息数量和最后一条消息
            LambdaQueryWrapper<AiMessage> msgWrapper = new LambdaQueryWrapper<>();
            msgWrapper.eq(AiMessage::getConversationId, conv.getId());
            msgWrapper.orderByDesc(AiMessage::getCreateTime);
            List<AiMessage> messages = messageMapper.selectList(msgWrapper);
            vo.setMessageCount(messages.size());
            if (!messages.isEmpty()) {
                String lastContent = messages.get(0).getContent();
                vo.setLastMessage(lastContent.length() > 100 ? lastContent.substring(0, 100) + "..." : lastContent);
            }
            return vo;
        }).collect(Collectors.toList());
        voPage.setRecords(voList);

        return voPage;
    }

    @Override
    public List<MessageVO> getMessages(Long conversationId, Long userId) {
        // 归属校验
        AiConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new BizException(ResultCode.FORBIDDEN);
        }

        List<AiMessage> messages = messageMapper.selectByConversationId(conversationId);
        return messages.stream().map(msg -> {
            MessageVO vo = new MessageVO();
            vo.setId(msg.getId());
            vo.setRole(msg.getRole());
            vo.setContent(msg.getContent());
            vo.setTokens(msg.getTokens());
            vo.setCreateTime(msg.getCreateTime());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteConversation(Long conversationId, Long userId) {
        AiConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new BizException(ResultCode.FORBIDDEN);
        }

        // 先删消息
        LambdaQueryWrapper<AiMessage> msgWrapper = new LambdaQueryWrapper<>();
        msgWrapper.eq(AiMessage::getConversationId, conversationId);
        messageMapper.delete(msgWrapper);

        // 再删对话
        conversationMapper.deleteById(conversationId);
        log.info("删除对话: id={}, userId={}", conversationId, userId);
    }

    @Override
    public AiConversation createConversation(Long userId, String modelType, String firstMessage) {
        AiConversation conversation = new AiConversation();
        conversation.setUserId(userId);
        conversation.setModelType(modelType);
        // 标题取前50个字符
        String title = firstMessage != null ? firstMessage.trim() : "新对话";
        if (title.length() > 50) {
            title = title.substring(0, 50) + "...";
        }
        conversation.setTitle(title);
        conversation.setCreateTime(LocalDateTime.now());
        conversation.setUpdateTime(LocalDateTime.now());
        conversationMapper.insert(conversation);
        return conversation;
    }
}
