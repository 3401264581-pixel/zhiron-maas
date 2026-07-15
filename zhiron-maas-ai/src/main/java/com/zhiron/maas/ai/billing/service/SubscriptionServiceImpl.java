package com.zhiron.maas.ai.billing.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.billing.entity.SysAiPlan;
import com.zhiron.maas.ai.billing.entity.SysUserPlan;
import com.zhiron.maas.ai.billing.mapper.SysAiPlanMapper;
import com.zhiron.maas.ai.billing.mapper.SysUserPlanMapper;
import com.zhiron.maas.ai.billing.vo.PlanVO;
import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.exception.BizException;
import com.zhiron.maas.ai.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SysAiPlanMapper planMapper;
    private final SysUserPlanMapper userPlanMapper;
    private final WalletService walletService;

    @Override
    public List<PlanVO> listAvailablePlans() {
        List<SysAiPlan> plans = planMapper.selectList(
                new LambdaQueryWrapper<SysAiPlan>()
                        .eq(SysAiPlan::getStatus, "1")
                        .orderByAsc(SysAiPlan::getPrice));

        return plans.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public String subscribe(Long planId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        // 1. 查询目标套餐
        SysAiPlan targetPlan = planMapper.selectById(planId);
        if (targetPlan == null || !"1".equals(targetPlan.getStatus())) {
            throw new BizException(ResultCode.NOT_FOUND.getCode(), "套餐不存在或已停用");
        }

        // 2. 查询用户当前套餐
        SysUserPlan currentUserPlan = userPlanMapper.selectOne(
                new LambdaQueryWrapper<SysUserPlan>()
                        .eq(SysUserPlan::getUserId, userId)
                        .eq(SysUserPlan::getStatus, "1"));

        // 3. 如果是免费套餐，不允许重复购买
        if ("free".equals(targetPlan.getPlanCode())) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "免费套餐已默认绑定，无需购买");
        }

        // 4. 检查是否已经是当前套餐
        if (currentUserPlan != null && currentUserPlan.getPlanId().equals(planId)) {
            // 检查是否过期，如果过期则续费
            if (currentUserPlan.getExpireTime() != null && currentUserPlan.getExpireTime().isBefore(LocalDateTime.now())) {
                // 续费：扣费 + 延长有效期
                walletService.consume(userId, targetPlan.getPrice(), "套餐续费 - " + targetPlan.getPlanName());
                currentUserPlan.setExpireTime(LocalDateTime.now().plusMonths(1));
                userPlanMapper.updateById(currentUserPlan);
                return "套餐续费成功，有效期延长至 " + currentUserPlan.getExpireTime();
            }
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "您已订购该套餐");
        }

        // 5. 扣费
        walletService.consume(userId, targetPlan.getPrice(), "套餐订购 - " + targetPlan.getPlanName());

        // 6. 更新或创建用户套餐
        if (currentUserPlan != null) {
            // 升级：更新套餐ID，重置配额，延长有效期
            currentUserPlan.setPlanId(planId);
            currentUserPlan.setUsedQuota(0L);
            currentUserPlan.setExpireTime(LocalDateTime.now().plusMonths(1));
            userPlanMapper.updateById(currentUserPlan);
            log.info("用户升级套餐: userId={}, planId={}, planName={}", userId, planId, targetPlan.getPlanName());
            return "套餐升级成功，已切换至 " + targetPlan.getPlanName();
        } else {
            // 新购：创建记录
            SysUserPlan newUserPlan = new SysUserPlan();
            newUserPlan.setUserId(userId);
            newUserPlan.setPlanId(planId);
            newUserPlan.setUsedQuota(0L);
            newUserPlan.setExpireTime(LocalDateTime.now().plusMonths(1));
            newUserPlan.setStatus("1");
            userPlanMapper.insert(newUserPlan);
            log.info("用户订购套餐: userId={}, planId={}, planName={}", userId, planId, targetPlan.getPlanName());
            return "套餐订购成功";
        }
    }

    @Override
    public PlanVO getUserCurrentPlan() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        SysUserPlan userPlan = userPlanMapper.selectOne(
                new LambdaQueryWrapper<SysUserPlan>()
                        .eq(SysUserPlan::getUserId, userId)
                        .eq(SysUserPlan::getStatus, "1"));

        if (userPlan == null) {
            return null;
        }

        SysAiPlan plan = planMapper.selectById(userPlan.getPlanId());
        if (plan == null) {
            return null;
        }

        PlanVO vo = convertToVO(plan);
        vo.setUsedQuota(userPlan.getUsedQuota());
        vo.setExpireTime(userPlan.getExpireTime());
        vo.setRemainingQuota(Math.max(0, plan.getTotalQuota() - userPlan.getUsedQuota()));

        // 计算是否过期
        if (userPlan.getExpireTime() != null) {
            vo.setExpired(userPlan.getExpireTime().isBefore(LocalDateTime.now()));
            vo.setExpiringSoon(userPlan.getExpireTime().isBefore(LocalDateTime.now().plusDays(7)));
        }

        return vo;
    }

    private PlanVO convertToVO(SysAiPlan plan) {
        PlanVO vo = new PlanVO();
        vo.setPlanId(plan.getPlanId());
        vo.setPlanName(plan.getPlanName());
        vo.setPlanCode(plan.getPlanCode());
        vo.setTotalQuota(plan.getTotalQuota());
        vo.setPrice(plan.getPrice());
        vo.setModelAccess(plan.getModelAccess());
        vo.setRateLimit(plan.getRateLimit());
        vo.setRemark(plan.getRemark());
        return vo;
    }
}
