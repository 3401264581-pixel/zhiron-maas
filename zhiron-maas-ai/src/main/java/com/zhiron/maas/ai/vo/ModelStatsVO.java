package com.zhiron.maas.ai.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

@Data
@ApiModel(description = "模型调用统计")
public class ModelStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("模型类型")
    private String modelType;

    @ApiModelProperty("调用次数")
    private Long callCount;

    @ApiModelProperty("总Token消耗")
    private Long totalTokens;
}
