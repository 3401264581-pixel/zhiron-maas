package com.zhiron.maas.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("ai_call_log")
@ApiModel(description = "AI调用日志实体")
public class AiCallLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("请求ID")
    private String requestId;

    @ApiModelProperty("模型类型")
    private String modelType;

    @ApiModelProperty("模型名称")
    private String modelName;

    @ApiModelProperty("输入内容")
    private String prompt;

    @ApiModelProperty("输出内容")
    private String response;

    @ApiModelProperty("输入Token数")
    private Integer promptTokens;

    @ApiModelProperty("输出Token数")
    private Integer completionTokens;

    @ApiModelProperty("总Token数")
    private Integer totalTokens;

    @ApiModelProperty("费用(元)")
    private BigDecimal costAmount;

    @ApiModelProperty("耗时(毫秒)")
    private Long durationMs;

    @ApiModelProperty("状态(0失败 1成功)")
    private String status;

    @ApiModelProperty("错误信息")
    private String errorMsg;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
