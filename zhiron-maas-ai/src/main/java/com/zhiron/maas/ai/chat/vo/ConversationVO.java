package com.zhiron.maas.ai.chat.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@ApiModel(description = "对话会话视图对象")
public class ConversationVO {

    @ApiModelProperty("会话ID")
    private Long id;

    @ApiModelProperty("对话标题")
    private String title;

    @ApiModelProperty("模型类型")
    private String modelType;

    @ApiModelProperty("消息数量")
    private Integer messageCount;

    @ApiModelProperty("最后一条消息预览")
    private String lastMessage;

    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty("更新时间")
    private LocalDateTime updateTime;
}
