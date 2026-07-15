package com.zhiron.maas.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiron.maas.ai.dto.LogQueryRequest;
import com.zhiron.maas.ai.entity.AiCallLog;
import com.zhiron.maas.ai.mapper.AiCallLogMapper;
import com.zhiron.maas.ai.vo.CallLogVO;
import com.zhiron.maas.ai.vo.LogStatsVO;
import com.zhiron.maas.ai.vo.ModelStatsVO;
import com.zhiron.maas.ai.vo.UserStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CallLogServiceImpl implements CallLogService {

    private final AiCallLogMapper aiCallLogMapper;

    @Override
    public IPage<CallLogVO> listLogs(LogQueryRequest request) {
        LambdaQueryWrapper<AiCallLog> wrapper = new LambdaQueryWrapper<>();

        if (request.getUsername() != null && !request.getUsername().isEmpty()) {
            wrapper.like(AiCallLog::getRequestId, request.getUsername());
        }
        if (request.getModelType() != null && !request.getModelType().isEmpty()) {
            wrapper.eq(AiCallLog::getModelType, request.getModelType());
        }
        if (request.getStatus() != null && !request.getStatus().isEmpty()) {
            wrapper.eq(AiCallLog::getStatus, request.getStatus());
        }
        if (request.getStartTime() != null && !request.getStartTime().isEmpty()) {
            wrapper.ge(AiCallLog::getCreateTime, LocalDateTime.parse(request.getStartTime(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        if (request.getEndTime() != null && !request.getEndTime().isEmpty()) {
            wrapper.le(AiCallLog::getCreateTime, LocalDateTime.parse(request.getEndTime(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }

        wrapper.orderByDesc(AiCallLog::getCreateTime);

        IPage<AiCallLog> page = aiCallLogMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);

        return page.convert(log -> {
            CallLogVO vo = new CallLogVO();
            BeanUtils.copyProperties(log, vo);
            return vo;
        });
    }

    @Override
    public LogStatsVO getTodayStats() {
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        LambdaQueryWrapper<AiCallLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(AiCallLog::getCreateTime, todayStart);
        wrapper.le(AiCallLog::getCreateTime, todayEnd);

        List<AiCallLog> todayLogs = aiCallLogMapper.selectList(wrapper);

        LogStatsVO stats = new LogStatsVO();
        long totalCalls = todayLogs.size();
        long successCalls = todayLogs.stream().filter(l -> "1".equals(l.getStatus())).count();
        long totalTokens = todayLogs.stream().mapToLong(l -> l.getTotalTokens() != null ? l.getTotalTokens() : 0).sum();
        BigDecimal totalCost = todayLogs.stream()
                .map(l -> l.getCostAmount() != null ? l.getCostAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        stats.setTodayCalls(totalCalls);
        stats.setTodayTokens(totalTokens);
        stats.setTodayCost(totalCost);
        stats.setSuccessRate(totalCalls > 0
                ? BigDecimal.valueOf(successCalls * 100.0 / totalCalls).setScale(1, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(100));

        return stats;
    }

    @Override
    public List<ModelStatsVO> getModelStats() {
        return aiCallLogMapper.selectModelStats();
    }

    @Override
    public List<UserStatsVO> getUserTop10() {
        return aiCallLogMapper.selectUserTop10();
    }
}
