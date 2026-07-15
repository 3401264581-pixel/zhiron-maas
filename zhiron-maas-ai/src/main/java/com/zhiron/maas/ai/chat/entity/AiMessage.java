package com.zhiron.maas.ai.chat.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("ai_message")
@ApiModel(description = "对话消息实体")
public class AiMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("会话ID")
    private Long conversationId;

    @ApiModelProperty("角色(user/assistant)")
    private String role;

    @ApiModelProperty("消息内容")
    private String content;

    @ApiModelProperty("Token数")
    private Integer tokens;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
