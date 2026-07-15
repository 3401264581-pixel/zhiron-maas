package com.zhiron.maas.ai.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.entity.AiModelConfig;
import com.zhiron.maas.ai.rbac.annotation.RequiresPermission;
import com.zhiron.maas.ai.service.AiModelService;
import com.zhiron.maas.ai.vo.ModelConfigVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai/model")
@RequiredArgsConstructor
@Api(tags = "AI模型管理接口")
public class ModelController {

    private final AiModelService aiModelService;

    @GetMapping("/list")
    @RequiresPermission("ai:model:list")
    @ApiOperation(value = "分页查询模型列表")
    public Result<IPage<ModelConfigVO>> list(
            @ApiParam("页码") @RequestParam(defaultValue = "1") int pageNum,
            @ApiParam("每页数量") @RequestParam(defaultValue = "10") int pageSize,
            @ApiParam("模型类型") @RequestParam(required = false) String modelType,
            @ApiParam("状态") @RequestParam(required = false) String status) {
        return Result.success(aiModelService.listModels(pageNum, pageSize, modelType, status));
    }

    @PostMapping("/add")
    @RequiresPermission("ai:model:list")
    @ApiOperation(value = "新增模型配置")
    public Result<Void> add(@RequestBody AiModelConfig config) {
        aiModelService.addModel(config);
        return Result.success();
    }

    @PutMapping("/update")
    @RequiresPermission("ai:model:list")
    @ApiOperation(value = "更新模型配置")
    public Result<Void> update(@RequestBody AiModelConfig config) {
        aiModelService.updateModel(config);
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    @RequiresPermission("ai:model:list")
    @ApiOperation(value = "删除模型配置")
    public Result<Void> delete(@ApiParam("模型ID") @PathVariable Long id) {
        aiModelService.deleteModel(id);
        return Result.success();
    }

    @PutMapping("/status/{id}/{status}")
    @RequiresPermission("ai:model:list")
    @ApiOperation(value = "启停模型")
    public Result<Void> changeStatus(
            @ApiParam("模型ID") @PathVariable Long id,
            @ApiParam("状态(0停用 1启用)") @PathVariable String status) {
        aiModelService.changeStatus(id, status);
        return Result.success();
    }
}
