package com.zhiron.maas.ai.dto;

import com.zhiron.maas.ai.chat.dto.AttachmentInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.util.List;

@Data
@ApiModel(description = "统一Chat请求体")
public class ChatRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "模型类型不能为空")
    @ApiModelProperty(value = "模型类型", required = true, example = "deepseek")
    private String modelType;

    @NotBlank(message = "用户输入不能为空")
    @ApiModelProperty(value = "用户输入", required = true)
    private String prompt;

    @ApiModelProperty(value = "系统提示词", example = "你是一个有用的助手")
    private String systemPrompt;

    @ApiModelProperty(value = "最大Token数")
    private Integer maxTokens;

    @ApiModelProperty(value = "温度(0-2)")
    private Double temperature;

    @ApiModelProperty(value = "用户ID")
    private Long userId;

    @ApiModelProperty(value = "会话ID(为空则新建会话)")
    private Long conversationId;

    @ApiModelProperty(value = "附件列表")
    private List<AttachmentInfo> attachments;
}
