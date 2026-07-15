package com.zhiron.maas.ai.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.dto.LogQueryRequest;
import com.zhiron.maas.ai.rbac.annotation.RequiresPermission;
import com.zhiron.maas.ai.service.CallLogService;
import com.zhiron.maas.ai.vo.CallLogVO;
import com.zhiron.maas.ai.vo.LogStatsVO;
import com.zhiron.maas.ai.vo.ModelStatsVO;
import com.zhiron.maas.ai.vo.UserStatsVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai/log")
@RequiredArgsConstructor
@Api(tags = "AI调用日志接口")
public class LogController {

    private final CallLogService callLogService;

    @GetMapping("/list")
    @RequiresPermission("ai:log:list")
    @ApiOperation(value = "分页查询日志")
    public Result<IPage<CallLogVO>> list(LogQueryRequest request) {
        return Result.success(callLogService.listLogs(request));
    }

    @GetMapping("/stats/today")
    @RequiresPermission("ai:log:list")
    @ApiOperation(value = "今日统计")
    public Result<LogStatsVO> todayStats() {
        return Result.success(callLogService.getTodayStats());
    }

    @GetMapping("/stats/model")
    @RequiresPermission("ai:log:list")
    @ApiOperation(value = "模型调用占比")
    public Result<List<ModelStatsVO>> modelStats() {
        return Result.success(callLogService.getModelStats());
    }

    @GetMapping("/stats/user")
    @RequiresPermission("ai:log:list")
    @ApiOperation(value = "用户调用排行Top10")
    public Result<List<UserStatsVO>> userTop10() {
        return Result.success(callLogService.getUserTop10());
    }
}
