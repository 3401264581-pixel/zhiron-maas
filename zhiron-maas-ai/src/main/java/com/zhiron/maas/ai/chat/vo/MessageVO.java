package com.zhiron.maas.ai.chat.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@ApiModel(description = "消息视图对象")
public class MessageVO {

    @ApiModelProperty("消息ID")
    private Long id;

    @ApiModelProperty("角色(user/assistant)")
    private String role;

    @ApiModelProperty("消息内容")
    private String content;

    @ApiModelProperty("Token数")
    private Integer tokens;

    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;
}
