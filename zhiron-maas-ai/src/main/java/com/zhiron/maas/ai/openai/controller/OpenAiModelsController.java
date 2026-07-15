package com.zhiron.maas.ai.openai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.billing.entity.SysAiPlan;
import com.zhiron.maas.ai.billing.entity.SysUserPlan;
import com.zhiron.maas.ai.billing.mapper.SysAiPlanMapper;
import com.zhiron.maas.ai.billing.mapper.SysUserPlanMapper;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.mapper.AiModelConfigMapper;
import com.zhiron.maas.ai.openai.service.ModelNameResolver;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * OpenAI 兼容的 /v1/models 端点
 */
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
@Api(tags = "OpenAI模型列表")
public class OpenAiModelsController {

    private final ModelNameResolver modelNameResolver;
    private final SysUserPlanMapper userPlanMapper;
    private final SysAiPlanMapper planMapper;
    private final AiModelConfigMapper modelConfigMapper;

    @GetMapping("/models")
    @ApiOperation(value = "获取模型列表", notes = "返回可用的AI模型列表，按用户套餐过滤")
    public ResponseEntity<?> listModels() {
        List<Map<String, Object>> allModels = modelNameResolver.getAvailableModels();

        // 获取当前用户ID（可能为null，未认证）
        Long userId = UserContext.getUserId();

        if (userId != null) {
            // 查用户套餐，过滤模型
            Set<String> allowedTypes = getAllowedModelTypes(userId);
            if (allowedTypes != null) {
                // 加载 modelVersion -> modelType 映射
                Map<String, String> versionToType = buildVersionToTypeMap();
                allModels = allModels.stream()
                        .filter(model -> {
                            String modelId = (String) model.get("id");
                            String modelType = versionToType.get(modelId.toLowerCase());
                            return modelType != null && allowedTypes.contains(modelType);
                        })
                        .collect(Collectors.toList());
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("object", "list");
        response.put("data", allModels);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/models/{modelId}")
    @ApiOperation(value = "获取模型详情", notes = "返回指定模型的详细信息")
    public ResponseEntity<?> getModel(@PathVariable String modelId) {
        List<Map<String, Object>> models = modelNameResolver.getAvailableModels();

        for (Map<String, Object> model : models) {
            if (modelId.equals(model.get("id"))) {
                return ResponseEntity.ok(model);
            }
        }

        Map<String, Object> error = new HashMap<>();
        Map<String, Object> errorBody = new HashMap<>();
        errorBody.put("message", "Model '" + modelId + "' not found");
        errorBody.put("type", "invalid_request_error");
        error.put("error", errorBody);

        return ResponseEntity.status(404).body(error);
    }

    /**
     * 获取当前用户可访问的模型信息（前端使用）
     */
    @GetMapping("/models/accessible")
    @ApiOperation(value = "获取用户可访问模型", notes = "返回当前用户套餐允许的模型列表")
    public ResponseEntity<?> getAccessibleModels() {
        Long userId = UserContext.getUserId();
        Map<String, Object> result = new HashMap<>();

        if (userId == null) {
            result.put("allowedModelTypes", Collections.emptyList());
            result.put("planName", "未登录");
            return ResponseEntity.ok(result);
        }

        SysUserPlan userPlan = userPlanMapper.selectOne(
                new LambdaQueryWrapper<SysUserPlan>()
                        .eq(SysUserPlan::getUserId, userId)
                        .eq(SysUserPlan::getStatus, "1"));

        if (userPlan == null) {
            result.put("allowedModelTypes", Collections.emptyList());
            result.put("planName", "未绑定套餐");
            return ResponseEntity.ok(result);
        }

        SysAiPlan plan = planMapper.selectById(userPlan.getPlanId());
        if (plan == null || plan.getModelAccess() == null) {
            result.put("allowedModelTypes", Collections.emptyList());
            result.put("planName", "未知套餐");
            return ResponseEntity.ok(result);
        }

        Set<String> allowedTypes = new HashSet<>(Arrays.asList(plan.getModelAccess().split(",")));
        result.put("allowedModelTypes", allowedTypes);
        result.put("planName", plan.getPlanName());
        result.put("modelAccess", plan.getModelAccess());

        return ResponseEntity.ok(result);
    }

    /**
     * 获取用户套餐允许的 modelType 集合
     */
    private Set<String> getAllowedModelTypes(Long userId) {
        SysUserPlan userPlan = userPlanMapper.selectOne(
                new LambdaQueryWrapper<SysUserPlan>()
                        .eq(SysUserPlan::getUserId, userId)
                        .eq(SysUserPlan::getStatus, "1"));
        if (userPlan == null) return null;

        SysAiPlan plan = planMapper.selectById(userPlan.getPlanId());
        if (plan == null || plan.getModelAccess() == null) return null;

        return new HashSet<>(Arrays.asList(plan.getModelAccess().split(",")));
    }

    /**
     * 构建 modelVersion -> modelType 映射
     */
    private Map<String, String> buildVersionToTypeMap() {
        List<AiModelConfig> configs = modelConfigMapper.selectList(
                new LambdaQueryWrapper<AiModelConfig>()
                        .eq(AiModelConfig::getStatus, "1"));

        Map<String, String> map = new HashMap<>();
        for (AiModelConfig config : configs) {
            if (config.getModelVersion() != null) {
                map.put(config.getModelVersion().toLowerCase(), config.getModelType());
            }
            if (config.getModelType() != null) {
                map.put(config.getModelType().toLowerCase(), config.getModelType());
            }
        }
        return map;
    }
}
