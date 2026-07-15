package com.zhiron.maas.ai.apikey.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.apikey.entity.SysApiKey;
import com.zhiron.maas.ai.apikey.mapper.SysApiKeyMapper;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private final SysApiKeyMapper sysApiKeyMapper;

    private static final String KEY_PREFIX = "sk-";
    private static final SecureRandom RANDOM = new SecureRandom();

    public SysApiKey generateKey(String name, String permissions) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        String apiKey = KEY_PREFIX + generateRandomString(32);

        SysApiKey key = new SysApiKey();
        key.setUserId(userId);
        key.setApiKey(apiKey);
        key.setName(name != null ? name : "Default Key");
        key.setPermissions(permissions != null ? permissions : "read_write");
        key.setStatus("1");
        key.setCreatedAt(LocalDateTime.now());
        sysApiKeyMapper.insert(key);

        return key;
    }

    public List<SysApiKey> listKeys() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        return sysApiKeyMapper.selectList(
                new LambdaQueryWrapper<SysApiKey>()
                        .eq(SysApiKey::getUserId, userId)
                        .eq(SysApiKey::getStatus, "1")
                        .orderByDesc(SysApiKey::getCreatedAt));
    }

    public void deleteKey(Long id) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        SysApiKey key = sysApiKeyMapper.selectById(id);
        if (key == null || !key.getUserId().equals(userId)) {
            throw new BizException(ResultCode.NOT_FOUND);
        }

        key.setStatus("0");
        sysApiKeyMapper.updateById(key);
    }

    public SysApiKey getKeyByKey(String apiKey) {
        return sysApiKeyMapper.selectOne(
                new LambdaQueryWrapper<SysApiKey>()
                        .eq(SysApiKey::getApiKey, apiKey)
                        .eq(SysApiKey::getStatus, "1"));
    }

    public void updateLastUsed(String apiKey) {
        SysApiKey key = getKeyByKey(apiKey);
        if (key != null) {
            key.setLastUsedAt(LocalDateTime.now());
            sysApiKeyMapper.updateById(key);
        }
    }

    private String generateRandomString(int length) {
        byte[] bytes = new byte[length];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).substring(0, length);
    }
}
