package com.zhiron.maas.ai.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(description = "统一Chat响应体")
public class ChatResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("请求ID")
    private String requestId;

    @ApiModelProperty("模型类型")
    private String modelType;

    @ApiModelProperty("模型名称")
    private String modelName;

    @ApiModelProperty("AI回复内容")
    private String content;

    @ApiModelProperty("输入Token数")
    private Integer promptTokens;

    @ApiModelProperty("输出Token数")
    private Integer completionTokens;

    @ApiModelProperty("总Token数")
    private Integer totalTokens;

    @ApiModelProperty("耗时(毫秒)")
    private Long durationMs;

    @ApiModelProperty("是否成功")
    private Boolean success;

    @ApiModelProperty("错误信息")
    private String errorMsg;

    @ApiModelProperty("会话ID")
    private Long conversationId;
}
