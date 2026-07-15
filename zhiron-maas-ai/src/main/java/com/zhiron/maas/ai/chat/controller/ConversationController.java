package com.zhiron.maas.ai.chat.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.chat.dto.ConversationQueryRequest;
import com.zhiron.maas.ai.chat.service.ConversationService;
import com.zhiron.maas.ai.chat.vo.ConversationVO;
import com.zhiron.maas.ai.chat.vo.MessageVO;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.rbac.annotation.RequiresPermission;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai/history")
@RequiredArgsConstructor
@Api(tags = "对话历史接口")
public class ConversationController {

    private final ConversationService conversationService;

    @GetMapping("/list")
    @RequiresPermission("ai:history:list")
    @ApiOperation(value = "对话历史列表", notes = "分页查询当前用户的对话历史")
    public Result<IPage<ConversationVO>> list(ConversationQueryRequest request) {
        Long userId = UserContext.getUserId();
        IPage<ConversationVO> page = conversationService.listConversations(request, userId);
        return Result.success(page);
    }

    @GetMapping("/{id}/messages")
    @RequiresPermission("ai:history:list")
    @ApiOperation(value = "对话消息列表", notes = "获取指定对话的所有消息")
    public Result<List<MessageVO>> messages(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        List<MessageVO> messages = conversationService.getMessages(id, userId);
        return Result.success(messages);
    }

    @DeleteMapping("/{id}")
    @RequiresPermission("ai:history:list")
    @ApiOperation(value = "删除对话", notes = "删除指定对话及其所有消息")
    public Result<Void> delete(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        conversationService.deleteConversation(id, userId);
        return Result.success();
    }
}
