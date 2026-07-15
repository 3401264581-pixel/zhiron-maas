package com.zhiron.maas.ai.apikey.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("sys_api_key")
@ApiModel(description = "API Key实体")
public class SysApiKey implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("API Key")
    private String apiKey;

    @ApiModelProperty("名称")
    private String name;

    @ApiModelProperty("权限(read/read_write)")
    private String permissions;

    @ApiModelProperty("状态(0禁用 1正常)")
    private String status;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("最后使用时间")
    @TableField("last_used_at")
    private LocalDateTime lastUsedAt;
}
