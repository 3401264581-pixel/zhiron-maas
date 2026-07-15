package com.zhiron.maas.ai.billing.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sys_ai_plan")
@ApiModel(description = "AI套餐实体")
public class SysAiPlan implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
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

    @ApiModelProperty("状态(0停用 1正常)")
    private String status;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
