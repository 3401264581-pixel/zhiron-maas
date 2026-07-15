package com.zhiron.maas.ai.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

@Data
@ApiModel(description = "日志查询请求")
public class LogQueryRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("页码")
    private int pageNum = 1;

    @ApiModelProperty("每页数量")
    private int pageSize = 10;

    @ApiModelProperty("用户名")
    private String username;

    @ApiModelProperty("模型类型")
    private String modelType;

    @ApiModelProperty("状态(0失败 1成功)")
    private String status;

    @ApiModelProperty("开始时间(yyyy-MM-dd HH:mm:ss)")
    private String startTime;

    @ApiModelProperty("结束时间(yyyy-MM-dd HH:mm:ss)")
    private String endTime;
}
