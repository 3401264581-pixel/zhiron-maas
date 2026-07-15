package com.zhiron.maas.ai.apikey.controller;

import com.zhiron.maas.ai.apikey.entity.SysApiKey;
import com.zhiron.maas.ai.apikey.service.ApiKeyService;
import com.zhiron.maas.ai.billing.service.TokenDeductionService;
import com.zhiron.maas.ai.common.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/apikey")
@RequiredArgsConstructor
@Api(tags = "API Key管理接口")
public class ApiKeyController {

    private final ApiKeyService apiKeyService;
    private final TokenDeductionService tokenDeductionService;

    @PostMapping("/generate")
    @ApiOperation(value = "生成API Key")
    public Result<SysApiKey> generate(@RequestBody(required = false) Map<String, String> params) {
        String name = params != null ? params.get("name") : null;
        String permissions = params != null ? params.get("permissions") : null;
        SysApiKey key = apiKeyService.generateKey(name, permissions);
        return Result.success(key);
    }

    @GetMapping("/list")
    @ApiOperation(value = "获取API Key列表")
    public Result<List<SysApiKey>> list() {
        List<SysApiKey> keys = apiKeyService.listKeys();
        return Result.success(keys);
    }

    @DeleteMapping("/{id}")
    @ApiOperation(value = "删除API Key")
    public Result<Void> delete(@PathVariable Long id) {
        apiKeyService.deleteKey(id);
        return Result.success();
    }

    @PostMapping("/test")
    @ApiOperation(value = "测试API Key", notes = "验证API Key是否有效，返回配额信息")
    public Result<Map<String, Object>> test(@RequestBody Map<String, String> params) {
        String apiKey = params.get("apiKey");
        if (apiKey == null || apiKey.isEmpty()) {
            return Result.fail("API Key不能为空");
        }

        SysApiKey key = apiKeyService.getKeyByKey(apiKey);
        if (key == null) {
            return Result.fail("API Key无效或已禁用");
        }

        // 获取用户配额信息
        Long remainingQuota = tokenDeductionService.getRemainingQuota(key.getUserId());

        Map<String, Object> result = new HashMap<>();
        result.put("valid", true);
        result.put("userId", key.getUserId());
        result.put("keyName", key.getName());
        result.put("permissions", key.getPermissions());
        result.put("remainingQuota", remainingQuota);

        return Result.success(result);
    }
}
