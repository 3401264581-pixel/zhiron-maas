package com.zhiron.maas.ai.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@ApiModel(description = "Dashboard概览数据")
public class DashboardOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("今日调用次数")
    private Long todayCalls;

    @ApiModelProperty("今日Token消耗")
    private Long todayTokens;

    @ApiModelProperty("在线模型数量")
    private Integer onlineModels;

    @ApiModelProperty("活跃用户数量")
    private Integer activeUsers;

    @ApiModelProperty("钱包余额")
    private BigDecimal walletBalance;

    @ApiModelProperty("剩余Token配额")
    private Long remainingQuota;

    @ApiModelProperty("本月调用次数")
    private Long monthCalls;
}
