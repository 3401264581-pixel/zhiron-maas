package com.zhiron.maas.ai.usage.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.entity.AiCallLog;
import com.zhiron.maas.ai.mapper.AiCallLogMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/usage")
@RequiredArgsConstructor
@Api(tags = "用量统计接口")
public class UsageController {

    private final AiCallLogMapper callLogMapper;

    @GetMapping("/stats")
    @ApiOperation(value = "获取用量统计")
    public Result<Map<String, Object>> getStats() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.fail(401, "未登录");
        }

        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime weekStart = LocalDate.now().minusDays(7).atStartOfDay();
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();

        // 今日统计
        Long todayCalls = callLogMapper.selectCount(
                new LambdaQueryWrapper<AiCallLog>()
                        .eq(AiCallLog::getUserId, userId)
                        .ge(AiCallLog::getCreateTime, todayStart));

        // 本周统计
        Long weekCalls = callLogMapper.selectCount(
                new LambdaQueryWrapper<AiCallLog>()
                        .eq(AiCallLog::getUserId, userId)
                        .ge(AiCallLog::getCreateTime, weekStart));

        // 本月统计
        Long monthCalls = callLogMapper.selectCount(
                new LambdaQueryWrapper<AiCallLog>()
                        .eq(AiCallLog::getUserId, userId)
                        .ge(AiCallLog::getCreateTime, monthStart));

        // 总调用次数
        Long totalCalls = callLogMapper.selectCount(
                new LambdaQueryWrapper<AiCallLog>()
                        .eq(AiCallLog::getUserId, userId));

        // 最近7天调用趋势
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = date.atTime(LocalTime.MAX);

            Long count = callLogMapper.selectCount(
                    new LambdaQueryWrapper<AiCallLog>()
                            .eq(AiCallLog::getUserId, userId)
                            .ge(AiCallLog::getCreateTime, dayStart)
                            .le(AiCallLog::getCreateTime, dayEnd));

            Map<String, Object> day = new HashMap<>();
            day.put("date", date.toString());
            day.put("count", count);
            trend.add(day);
        }

        // 模型调用占比
        List<AiCallLog> allLogs = callLogMapper.selectList(
                new LambdaQueryWrapper<AiCallLog>()
                        .eq(AiCallLog::getUserId, userId));

        Map<String, Long> modelCounts = allLogs.stream()
                .collect(Collectors.groupingBy(AiCallLog::getModelType, Collectors.counting()));

        List<Map<String, Object>> modelStats = new ArrayList<>();
        modelCounts.forEach((model, count) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("model", model);
            item.put("count", count);
            modelStats.add(item);
        });

        Map<String, Object> stats = new HashMap<>();
        stats.put("todayCalls", todayCalls);
        stats.put("weekCalls", weekCalls);
        stats.put("monthCalls", monthCalls);
        stats.put("totalCalls", totalCalls);
        stats.put("trend", trend);
        stats.put("modelStats", modelStats);

        return Result.success(stats);
    }

    @GetMapping("/records")
    @ApiOperation(value = "获取调用记录")
    public Result<List<AiCallLog>> getRecords() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.fail(401, "未登录");
        }

        List<AiCallLog> records = callLogMapper.selectList(
                new LambdaQueryWrapper<AiCallLog>()
                        .eq(AiCallLog::getUserId, userId)
                        .orderByDesc(AiCallLog::getCreateTime)
                        .last("LIMIT 100"));

        return Result.success(records);
    }
}
