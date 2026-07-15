package com.zhiron.maas.ai.chat.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel(description = "对话历史查询请求")
public class ConversationQueryRequest {

    @ApiModelProperty(value = "页码", example = "1")
    private Integer pageNum = 1;

    @ApiModelProperty(value = "每页条数", example = "10")
    private Integer pageSize = 10;

    @ApiModelProperty(value = "关键词(搜索标题)")
    private String keyword;

    @ApiModelProperty(value = "模型类型")
    private String modelType;
}
