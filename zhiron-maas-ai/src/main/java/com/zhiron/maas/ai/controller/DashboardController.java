package com.zhiron.maas.ai.controller;

import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.service.DashboardService;
import com.zhiron.maas.ai.vo.DashboardOverviewVO;
import com.zhiron.maas.ai.vo.DashboardTrendVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@Api(tags = "Dashboard数据接口")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/overview")
    @ApiOperation(value = "概览数据")
    public Result<DashboardOverviewVO> overview() {
        return Result.success(dashboardService.getOverview());
    }

    @GetMapping("/trend")
    @ApiOperation(value = "近7天趋势")
    public Result<DashboardTrendVO> trend() {
        return Result.success(dashboardService.getTrend());
    }
}
