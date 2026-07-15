package com.zhiron.maas.ai.chat.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel(description = "附件信息")
public class AttachmentInfo {

    @ApiModelProperty("文件名")
    private String fileName;

    @ApiModelProperty("服务器文件路径")
    private String filePath;

    @ApiModelProperty("可访问URL")
    private String fileUrl;

    @ApiModelProperty("文件类型(MIME)")
    private String fileType;

    @ApiModelProperty("文件大小(字节)")
    private Long fileSize;
}
