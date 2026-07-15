package com.zhiron.maas.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("ai_model_config")
@ApiModel(description = "AI模型配置实体")
public class AiModelConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("模型名称")
    private String modelName;

    @ApiModelProperty("模型类型(deepseek/openai/qwen/zhipu)")
    private String modelType;

    @ApiModelProperty("API地址")
    private String apiUrl;

    @ApiModelProperty("API密钥")
    private String apiKey;

    @ApiModelProperty("模型版本")
    private String modelVersion;

    @ApiModelProperty("最大Token数")
    private Integer maxTokens;

    @ApiModelProperty("温度")
    private BigDecimal temperature;

    @ApiModelProperty("状态(0停用 1正常)")
    private String status;

    @ApiModelProperty("输入token价格(每1000个)")
    private BigDecimal pricePer1kInput;

    @ApiModelProperty("输出token价格(每1000个)")
    private BigDecimal pricePer1kOutput;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建者")
    private String createBy;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @ApiModelProperty("更新者")
    private String updateBy;

    @ApiModelProperty("更新时间")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
