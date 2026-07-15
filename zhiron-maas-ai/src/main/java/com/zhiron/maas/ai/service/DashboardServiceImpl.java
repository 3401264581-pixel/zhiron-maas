package com.zhiron.maas.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.billing.entity.SysAiPlan;
import com.zhiron.maas.ai.billing.entity.SysUserPlan;
import com.zhiron.maas.ai.billing.mapper.SysAiPlanMapper;
import com.zhiron.maas.ai.billing.mapper.SysUserPlanMapper;
import com.zhiron.maas.ai.component.TokenStatistician;
import com.zhiron.maas.ai.entity.AiCallLog;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.mapper.AiCallLogMapper;
import com.zhiron.maas.ai.mapper.AiModelConfigMapper;
import com.zhiron.maas.ai.vo.DashboardOverviewVO;
import com.zhiron.maas.ai.vo.DashboardTrendVO;
import com.zhiron.maas.ai.wallet.entity.SysWallet;
import com.zhiron.maas.ai.wallet.mapper.SysWalletMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Data
class DailyTrendRow {
    private String dates;
    private Long callCounts;
    private Long tokenCounts;
}

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final AiCallLogMapper aiCallLogMapper;
    private final AiModelConfigMapper aiModelConfigMapper;
    private final TokenStatistician tokenStatistician;
    private final SysWalletMapper walletMapper;
    private final SysUserPlanMapper userPlanMapper;
    private final SysAiPlanMapper planMapper;

    @Override
    public DashboardOverviewVO getOverview() {
        DashboardOverviewVO vo = new DashboardOverviewVO();

        Long userId = UserContext.getUserId();

        // 今日调用次数
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        Long todayCalls = aiCallLogMapper.selectCount(
                new LambdaQueryWrapper<AiCallLog>()
                        .ge(AiCallLog::getCreateTime, todayStart));
        vo.setTodayCalls(todayCalls);

        // 今日Token消耗（从Redis获取实时数据）
        long totalTokens = 0;
        for (String modelType : new String[]{"deepseek", "openai", "qwen", "zhipu", "mimo"}) {
            totalTokens += tokenStatistician.getDailyTokens(modelType);
        }
        vo.setTodayTokens(totalTokens);

        // 在线模型数量
        Long onlineModels = aiModelConfigMapper.selectCount(
                new LambdaQueryWrapper<AiModelConfig>()
                        .eq(AiModelConfig::getStatus, "1"));
        vo.setOnlineModels(onlineModels.intValue());

        // 今日活跃用户数
        List<AiCallLog> todayLogs = aiCallLogMapper.selectList(
                new LambdaQueryWrapper<AiCallLog>()
                        .ge(AiCallLog::getCreateTime, todayStart)
                        .select(AiCallLog::getUserId));
        long activeUsers = todayLogs.stream()
                .map(AiCallLog::getUserId)
                .distinct()
                .count();
        vo.setActiveUsers((int) activeUsers);

        // 本月调用次数
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        Long monthCalls = aiCallLogMapper.selectCount(
                new LambdaQueryWrapper<AiCallLog>()
                        .eq(AiCallLog::getUserId, userId)
                        .ge(AiCallLog::getCreateTime, monthStart));
        vo.setMonthCalls(monthCalls);

        // 钱包余额
        if (userId != null) {
            SysWallet wallet = walletMapper.selectOne(
                    new LambdaQueryWrapper<SysWallet>()
                            .eq(SysWallet::getUserId, userId));
            vo.setWalletBalance(wallet != null ? wallet.getBalance() : BigDecimal.ZERO);

            // 剩余Token配额
            SysUserPlan userPlan = userPlanMapper.selectOne(
                    new LambdaQueryWrapper<SysUserPlan>()
                            .eq(SysUserPlan::getUserId, userId)
                            .eq(SysUserPlan::getStatus, "1"));
            if (userPlan != null) {
                SysAiPlan plan = planMapper.selectById(userPlan.getPlanId());
                if (plan != null) {
                    vo.setRemainingQuota(Math.max(0, plan.getTotalQuota() - userPlan.getUsedQuota()));
                }
            }
        }

        return vo;
    }

    @Override
    public DashboardTrendVO getTrend() {
        // 从数据库查询近7天趋势
        List<java.util.Map<String, Object>> dbTrend = aiCallLogMapper.selectDailyTrend(7);

        // 构建完整的7天数据（补零）
        List<String> dates = new ArrayList<>();
        List<Long> callCounts = new ArrayList<>();
        List<Long> tokenCounts = new ArrayList<>();

        for (int i = 6; i >= 0; i--) {
            String date = LocalDate.now().minusDays(i).format(java.time.format.DateTimeFormatter.ofPattern("MM-dd"));
            dates.add(date);

            java.util.Map<String, Object> dayData = dbTrend.stream()
                    .filter(d -> date.equals(d.get("dates")))
                    .findFirst()
                    .orElse(null);

            callCounts.add(dayData != null ? ((Number) dayData.get("callCounts")).longValue() : 0L);
            tokenCounts.add(dayData != null ? ((Number) dayData.get("tokenCounts")).longValue() : 0L);
        }

        DashboardTrendVO trend = new DashboardTrendVO();
        trend.setDates(dates);
        trend.setCallCounts(callCounts);
        trend.setTokenCounts(tokenCounts);
        return trend;
    }
}
