package com.zhiron.maas.ai.wallet.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sys_wallet")
@ApiModel(description = "用户钱包实体")
public class SysWallet implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId
    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("余额")
    private BigDecimal balance;

    @ApiModelProperty("累计充值")
    private BigDecimal totalRecharged;

    @ApiModelProperty("累计消费")
    private BigDecimal totalConsumed;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
