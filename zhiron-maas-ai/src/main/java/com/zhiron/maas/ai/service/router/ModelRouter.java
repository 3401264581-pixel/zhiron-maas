package com.zhiron.maas.ai.service.router;

import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.dto.ChatRequest;
import com.zhiron.maas.ai.dto.ChatResponse;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.exception.BizException;
import com.zhiron.maas.ai.mapper.AiModelConfigMapper;
import com.zhiron.maas.ai.service.factory.ModelFactory;
import com.zhiron.maas.ai.service.strategy.ModelStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 模型路由器 — 负责查找配置 + 缓存 + 路由到对应策略
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ModelRouter {

    private static final String CACHE_PREFIX = "ai:model:config:";
    private static final long CACHE_TTL = 3600;

    private final ModelFactory modelFactory;
    private final AiModelConfigMapper modelConfigMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 路由并执行Chat请求
     *
     * @param request Chat请求
     * @return Chat响应
     */
    public ChatResponse route(ChatRequest request) {
        String modelType = request.getModelType();

        // 1. 获取模型配置（优先Redis缓存）
        AiModelConfig config = getModelConfig(modelType);

        // 2. 校验模型状态
        if (!"1".equals(config.getStatus())) {
            throw new BizException(ResultCode.MODEL_DISABLED);
        }

        // 3. 获取策略并执行
        ModelStrategy strategy = modelFactory.getStrategy(modelType);
        return strategy.chat(request, config);
    }

    /**
     * 获取模型配置（带缓存，公开给流式控制器使用）
     */
    @SuppressWarnings("unchecked")
    public AiModelConfig getModelConfig(String modelType) {
        String cacheKey = CACHE_PREFIX + modelType;

        // 优先从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof AiModelConfig) {
            return (AiModelConfig) cached;
        }

        // 缓存未命中，查数据库
        AiModelConfig config = modelConfigMapper.selectByModelType(modelType);
        if (config == null) {
            throw new BizException(ResultCode.MODEL_NOT_FOUND);
        }

        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, config, CACHE_TTL, TimeUnit.SECONDS);
        return config;
    }

    /**
     * 清除指定模型缓存
     */
    public void evictCache(String modelType) {
        redisTemplate.delete(CACHE_PREFIX + modelType);
        log.info("清除模型缓存: {}", modelType);
    }
}
