package com.zhiron.maas.ai.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@ApiModel(description = "模型配置VO")
public class ModelConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("模型名称")
    private String modelName;

    @ApiModelProperty("模型类型")
    private String modelType;

    @ApiModelProperty("API地址")
    private String apiUrl;

    @ApiModelProperty("模型版本")
    private String modelVersion;

    @ApiModelProperty("最大Token数")
    private Integer maxTokens;

    @ApiModelProperty("温度")
    private BigDecimal temperature;

    @ApiModelProperty("状态(0停用 1正常)")
    private String status;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty("更新时间")
    private LocalDateTime updateTime;
}
