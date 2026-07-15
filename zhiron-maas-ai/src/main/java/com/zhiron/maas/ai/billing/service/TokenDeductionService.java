package com.zhiron.maas.ai.billing.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.billing.entity.SysAiPlan;
import com.zhiron.maas.ai.billing.entity.SysUserPlan;
import com.zhiron.maas.ai.billing.mapper.SysAiPlanMapper;
import com.zhiron.maas.ai.billing.mapper.SysUserPlanMapper;
import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.dto.ChatResponse;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.exception.BizException;
import com.zhiron.maas.ai.mapper.AiModelConfigMapper;
import com.zhiron.maas.ai.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenDeductionService {

    private static final String QUOTA_CACHE_PREFIX = "ai:user:quota:";
    private static final String MODEL_WEIGHT_KEY = "ai:model:weight:";

    private final SysUserPlanMapper userPlanMapper;
    private final SysAiPlanMapper planMapper;
    private final AiModelConfigMapper modelConfigMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final WalletService walletService;

    /**
     * 检查用户配额是否充足
     */
    public void checkQuota(Long userId, String modelType) {
        if (userId == null) return;

        SysUserPlan userPlan = getUserPlan(userId);
        if (userPlan == null) {
            throw new BizException(ResultCode.TOKEN_EXCEEDED.getCode(), "未绑定套餐，请联系管理员");
        }

        // 检查套餐是否过期，过期则自动降级为免费套餐
        if (userPlan.getExpireTime() != null && userPlan.getExpireTime().isBefore(java.time.LocalDateTime.now())) {
            if (userPlan.getPlanId() != 1L) {
                // 非免费套餐过期，自动降级
                userPlan.setPlanId(1L);
                userPlan.setUsedQuota(0L);
                userPlan.setExpireTime(java.time.LocalDateTime.of(2099, 12, 31, 23, 59, 59));
                userPlanMapper.updateById(userPlan);
                redisTemplate.delete(QUOTA_CACHE_PREFIX + userId);
                log.info("套餐过期自动降级: userId={}", userId);
            } else {
                throw new BizException(ResultCode.TOKEN_EXCEEDED.getCode(), "套餐已过期，请续费");
            }
        }

        // 检查模型访问权限
        SysAiPlan plan = getPlan(userPlan.getPlanId());
        if (plan != null && plan.getModelAccess() != null) {
            // 精确匹配：将modelAccess按逗号分割成Set，检查modelType是否在Set中
            java.util.Set<String> allowedModels = new java.util.HashSet<>(
                java.util.Arrays.asList(plan.getModelAccess().split(","))
            );
            if (!allowedModels.contains(modelType)) {
                throw new BizException(ResultCode.FORBIDDEN.getCode(), "当前套餐不支持该模型，请升级套餐");
            }
        }

        // 检查配额
        if (plan != null && userPlan.getUsedQuota() >= plan.getTotalQuota()) {
            throw new BizException(ResultCode.TOKEN_EXCEEDED.getCode(), "Token配额已用完，请升级套餐");
        }
    }

    /**
     * 执行扣费
     */
    public void deduct(Long userId, ChatResponse response) {
        if (userId == null || response.getTotalTokens() == null) return;

        try {
            // 扣减token配额
            int affected = userPlanMapper.deductQuota(userId, (long) response.getTotalTokens());
            if (affected > 0) {
                // 清除缓存
                redisTemplate.delete(QUOTA_CACHE_PREFIX + userId);
                log.debug("Token配额扣减成功: userId={}, tokens={}", userId, response.getTotalTokens());
            }

            // 扣减钱包余额
            BigDecimal cost = calculateCost(response.getModelType(), response.getTotalTokens());
            if (cost.compareTo(BigDecimal.ZERO) > 0) {
                walletService.consume(userId, cost, "AI调用费用 - " + response.getModelName());
                log.debug("钱包扣费成功: userId={}, cost={}", userId, cost);
            }
        } catch (Exception e) {
            log.error("扣费异常: userId={}, error={}", userId, e.getMessage());
        }
    }

    /**
     * 计算费用（按模型配置价格）
     */
    public BigDecimal calculateCost(String modelType, int totalTokens) {
        // 获取模型配置
        AiModelConfig config = modelConfigMapper.selectOne(
                new LambdaQueryWrapper<AiModelConfig>()
                        .eq(AiModelConfig::getModelType, modelType)
                        .eq(AiModelConfig::getStatus, "1")
                        .last("LIMIT 1"));

        if (config != null && config.getPricePer1kInput() != null) {
            // 使用配置价格，假设输入输出各占一半
            int inputTokens = totalTokens / 2;
            int outputTokens = totalTokens - inputTokens;
            BigDecimal inputCost = config.getPricePer1kInput().multiply(new BigDecimal(inputTokens)).divide(new BigDecimal(1000), 4, BigDecimal.ROUND_HALF_UP);
            BigDecimal outputCost = config.getPricePer1kOutput().multiply(new BigDecimal(outputTokens)).divide(new BigDecimal(1000), 4, BigDecimal.ROUND_HALF_UP);
            return inputCost.add(outputCost);
        }

        // 默认权重
        double weight = getModelWeight(modelType);
        return new BigDecimal(totalTokens).multiply(new BigDecimal(weight));
    }

    /**
     * 获取模型权重（备用）
     */
    private double getModelWeight(String modelType) {
        String key = MODEL_WEIGHT_KEY + modelType;
        Object val = redisTemplate.opsForValue().get(key);
        if (val != null) {
            return Double.parseDouble(val.toString());
        }
        double weight;
        switch (modelType) {
            case "openai": weight = 0.002; break;
            case "qwen": weight = 0.0008; break;
            case "zhipu": weight = 0.001; break;
            case "mimo": weight = 0.0008; break;
            default: weight = 0.0001; break;
        }
        redisTemplate.opsForValue().set(key, weight, 24, TimeUnit.HOURS);
        return weight;
    }

    /**
     * 获取用户剩余配额
     */
    public Long getRemainingQuota(Long userId) {
        SysUserPlan userPlan = getUserPlan(userId);
        if (userPlan == null) return 0L;
        SysAiPlan plan = getPlan(userPlan.getPlanId());
        if (plan == null) return 0L;
        return Math.max(0, plan.getTotalQuota() - userPlan.getUsedQuota());
    }

    private SysUserPlan getUserPlan(Long userId) {
        return userPlanMapper.selectOne(
                new LambdaQueryWrapper<SysUserPlan>()
                        .eq(SysUserPlan::getUserId, userId)
                        .eq(SysUserPlan::getStatus, "1"));
    }

    private SysAiPlan getPlan(Long planId) {
        return planMapper.selectById(planId);
    }
}
