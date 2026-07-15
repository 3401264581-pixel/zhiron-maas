package com.zhiron.maas.ai.billing.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@ApiModel(description = "套餐视图对象")
public class PlanVO {

    @ApiModelProperty("套餐ID")
    private Long planId;

    @ApiModelProperty("套餐名称")
    private String planName;

    @ApiModelProperty("套餐编码(free/pro/enterprise)")
    private String planCode;

    @ApiModelProperty("Token总配额")
    private Long totalQuota;

    @ApiModelProperty("价格(元/月)")
    private BigDecimal price;

    @ApiModelProperty("可访问模型(逗号分隔)")
    private String modelAccess;

    @ApiModelProperty("QPS限制")
    private Integer rateLimit;

    @ApiModelProperty("备注")
    private String remark;

    // 用户套餐相关字段
    @ApiModelProperty("已使用配额")
    private Long usedQuota;

    @ApiModelProperty("剩余配额")
    private Long remainingQuota;

    @ApiModelProperty("过期时间")
    private LocalDateTime expireTime;

    @ApiModelProperty("是否已过期")
    private Boolean expired;

    @ApiModelProperty("是否即将到期(7天内)")
    private Boolean expiringSoon;
}
