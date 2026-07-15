package com.zhiron.maas.ai.rbac.service;

import com.zhiron.maas.ai.rbac.mapper.SysMenuMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionService {

    private static final String ROLES_CACHE_PREFIX = "rbac:roles:";
    private static final String PERMS_CACHE_PREFIX = "rbac:perms:";
    private static final long CACHE_TTL_MINUTES = 30;

    private final SysMenuMapper sysMenuMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 获取用户角色标识集合（带Redis缓存）
     */
    @SuppressWarnings("unchecked")
    public Set<String> getUserRoles(Long userId) {
        String key = ROLES_CACHE_PREFIX + userId;
        try {
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof Set) {
                return (Set<String>) cached;
            }
        } catch (Exception e) {
            log.warn("Redis读取用户角色缓存失败: {}", e.getMessage());
        }

        Set<String> roles = sysMenuMapper.selectRoleKeysByUserId(userId);
        if (roles == null) {
            roles = new HashSet<>();
        }

        try {
            redisTemplate.opsForValue().set(key, roles, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("Redis写入用户角色缓存失败: {}", e.getMessage());
        }

        return roles;
    }

    /**
     * 获取用户权限标识集合（带Redis缓存）
     */
    @SuppressWarnings("unchecked")
    public Set<String> getUserPermissions(Long userId) {
        String key = PERMS_CACHE_PREFIX + userId;
        try {
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof Set) {
                return (Set<String>) cached;
            }
        } catch (Exception e) {
            log.warn("Redis读取用户权限缓存失败: {}", e.getMessage());
        }

        Set<String> permissions = sysMenuMapper.selectPermsByUserId(userId);
        if (permissions == null) {
            permissions = new HashSet<>();
        }

        try {
            redisTemplate.opsForValue().set(key, permissions, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("Redis写入用户权限缓存失败: {}", e.getMessage());
        }

        return permissions;
    }

    /**
     * 清除用户权限缓存（角色变更时调用）
     */
    public void clearCache(Long userId) {
        try {
            redisTemplate.delete(ROLES_CACHE_PREFIX + userId);
            redisTemplate.delete(PERMS_CACHE_PREFIX + userId);
        } catch (Exception e) {
            log.warn("Redis清除用户权限缓存失败: {}", e.getMessage());
        }
    }
}
