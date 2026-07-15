package com.zhiron.maas.ai.component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * Token统计组件 — 使用Redis进行实时Token消耗统计
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TokenStatistician {

    private static final String TOKEN_PREFIX = "ai:token:";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 记录Token消耗（按模型+日期）
     */
    public void recordTokens(String modelType, int totalTokens) {
        String key = TOKEN_PREFIX + modelType + ":" + LocalDate.now().format(DATE_FMT);
        redisTemplate.opsForValue().increment(key, totalTokens);
        redisTemplate.expire(key, 7, TimeUnit.DAYS);
    }

    /**
     * 记录Token消耗（按用户+日期）
     */
    public void recordUserTokens(Long userId, int totalTokens) {
        String key = TOKEN_PREFIX + "user:" + userId + ":" + LocalDate.now().format(DATE_FMT);
        redisTemplate.opsForValue().increment(key, totalTokens);
        redisTemplate.expire(key, 7, TimeUnit.DAYS);
    }

    /**
     * 获取模型当日Token消耗
     */
    public Long getDailyTokens(String modelType) {
        String key = TOKEN_PREFIX + modelType + ":" + LocalDate.now().format(DATE_FMT);
        Object val = redisTemplate.opsForValue().get(key);
        return val != null ? Long.parseLong(val.toString()) : 0L;
    }

    /**
     * 获取用户当日Token消耗
     */
    public Long getDailyUserTokens(Long userId) {
        String key = TOKEN_PREFIX + "user:" + userId + ":" + LocalDate.now().format(DATE_FMT);
        Object val = redisTemplate.opsForValue().get(key);
        return val != null ? Long.parseLong(val.toString()) : 0L;
    }
}
