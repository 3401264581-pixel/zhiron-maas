package com.zhiron.maas.ai.openai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.mapper.AiModelConfigMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 模型名称解析服务
 * 支持精确匹配 modelVersion 和模糊匹配 modelType
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelNameResolver {

    private static final String CACHE_PREFIX = "ai:model:names:";
    private static final long CACHE_TTL = 3600;

    private final AiModelConfigMapper modelConfigMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 解析模型名称为内部 modelType
     *
     * @param modelName 用户传入的模型名称（如 deepseek-chat, gpt-4 等）
     * @return 内部 modelType（如 deepseek, openai 等）
     */
    public String resolve(String modelName) {
        if (modelName == null || modelName.isEmpty()) {
            return "deepseek";
        }

        String lowerName = modelName.toLowerCase();

        // 1. 优先精确匹配 modelVersion
        String modelType = matchByModelVersion(lowerName);
        if (modelType != null) {
            return modelType;
        }

        // 2. 模糊匹配 modelType
        return matchByModelType(lowerName);
    }

    /**
     * 精确匹配 modelVersion
     */
    private String matchByModelVersion(String modelName) {
        Map<String, String> versionMap = getVersionMap();
        return versionMap.get(modelName);
    }

    /**
     * 模糊匹配 modelType
     */
    private String matchByModelType(String modelName) {
        if (modelName.contains("deepseek")) return "deepseek";
        if (modelName.contains("gpt") || modelName.contains("openai")) return "openai";
        if (modelName.contains("qwen") || modelName.contains("tongyi")) return "qwen";
        if (modelName.contains("glm") || modelName.contains("zhipu")) return "zhipu";
        if (modelName.contains("mimo")) return "mimo";
        if (modelName.contains("claude")) return "deepseek";
        return "deepseek";
    }

    /**
     * 获取所有可用模型版本映射（带缓存）
     */
    @SuppressWarnings("unchecked")
    private Map<String, String> getVersionMap() {
        String cacheKey = CACHE_PREFIX + "version_map";

        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof Map) {
            return (Map<String, String>) cached;
        }

        // 从数据库加载
        List<AiModelConfig> configs = modelConfigMapper.selectList(
                new LambdaQueryWrapper<AiModelConfig>()
                        .eq(AiModelConfig::getStatus, "1"));

        Map<String, String> versionMap = new HashMap<>();
        for (AiModelConfig config : configs) {
            if (config.getModelVersion() != null && !config.getModelVersion().isEmpty()) {
                versionMap.put(config.getModelVersion().toLowerCase(), config.getModelType());
            }
        }

        redisTemplate.opsForValue().set(cacheKey, versionMap, CACHE_TTL, TimeUnit.SECONDS);
        return versionMap;
    }

    /**
     * 获取所有可用模型列表（用于 /v1/models 端点）
     */
    public List<Map<String, Object>> getAvailableModels() {
        List<AiModelConfig> configs = modelConfigMapper.selectList(
                new LambdaQueryWrapper<AiModelConfig>()
                        .eq(AiModelConfig::getStatus, "1"));

        List<Map<String, Object>> models = new ArrayList<>();
        for (AiModelConfig config : configs) {
            Map<String, Object> model = new HashMap<>();
            model.put("id", config.getModelVersion() != null ? config.getModelVersion() : config.getModelType());
            model.put("object", "model");
            model.put("created", config.getCreateTime() != null ? config.getCreateTime().atZone(java.time.ZoneId.systemDefault()).toEpochSecond() : System.currentTimeMillis() / 1000);
            model.put("owned_by", "zhiron-maas");
            models.add(model);
        }

        return models;
    }

    /**
     * 清除缓存
     */
    public void evictCache() {
        Set<String> keys = redisTemplate.keys(CACHE_PREFIX + "*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
        log.info("清除模型名称缓存");
    }
}
