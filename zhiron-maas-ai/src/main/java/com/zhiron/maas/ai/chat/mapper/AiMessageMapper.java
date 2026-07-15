package com.zhiron.maas.ai.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zhiron.maas.ai.chat.entity.AiMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AiMessageMapper extends BaseMapper<AiMessage> {

    List<AiMessage> selectByConversationId(@Param("conversationId") Long conversationId);
}
