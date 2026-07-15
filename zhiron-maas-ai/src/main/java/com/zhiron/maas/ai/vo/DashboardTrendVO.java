package com.zhiron.maas.ai.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
@ApiModel(description = "Dashboard趋势数据")
public class DashboardTrendVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("日期列表(近7天)")
    private List<String> dates;

    @ApiModelProperty("每日调用次数")
    private List<Long> callCounts;

    @ApiModelProperty("每日Token消耗")
    private List<Long> tokenCounts;
}
