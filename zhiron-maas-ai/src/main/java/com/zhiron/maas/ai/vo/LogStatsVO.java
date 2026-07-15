package com.zhiron.maas.ai.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@ApiModel(description = "日志统计概览")
public class LogStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("今日调用次数")
    private Long todayCalls;

    @ApiModelProperty("今日Token消耗")
    private Long todayTokens;

    @ApiModelProperty("今日费用(元)")
    private BigDecimal todayCost;

    @ApiModelProperty("成功率(%)")
    private BigDecimal successRate;
}
