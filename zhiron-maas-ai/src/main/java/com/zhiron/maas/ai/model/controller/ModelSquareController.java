package com.zhiron.maas.ai.model.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.mapper.AiModelConfigMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/models")
@RequiredArgsConstructor
@Api(tags = "模型广场接口")
public class ModelSquareController {

    private final AiModelConfigMapper modelConfigMapper;

    @GetMapping("/list")
    @ApiOperation(value = "获取模型广场列表")
    public Result<List<Map<String, Object>>> list() {
        List<AiModelConfig> configs = modelConfigMapper.selectList(
                new LambdaQueryWrapper<AiModelConfig>()
                        .eq(AiModelConfig::getStatus, "1")
                        .orderByAsc(AiModelConfig::getModelType));

        List<Map<String, Object>> result = configs.stream().map(config -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", config.getId());
            item.put("modelName", config.getModelName());
            item.put("modelType", config.getModelType());
            item.put("modelVersion", config.getModelVersion());
            item.put("maxTokens", config.getMaxTokens());
            item.put("temperature", config.getTemperature());
            item.put("pricePer1kInput", config.getPricePer1kInput());
            item.put("pricePer1kOutput", config.getPricePer1kOutput());
            item.put("remark", config.getRemark());
            return item;
        }).collect(Collectors.toList());

        return Result.success(result);
    }
}
