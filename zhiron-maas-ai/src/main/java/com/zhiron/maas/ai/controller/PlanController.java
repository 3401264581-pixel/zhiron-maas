package com.zhiron.maas.ai.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.zhiron.maas.ai.billing.entity.SysAiPlan;
import com.zhiron.maas.ai.billing.entity.SysUserPlan;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.rbac.annotation.RequiresPermission;
import com.zhiron.maas.ai.service.PlanService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai/plan")
@RequiredArgsConstructor
@Api(tags = "套餐管理接口")
public class PlanController {

    private final PlanService planService;

    @GetMapping("/list")
    @RequiresPermission("system:plan:list")
    @ApiOperation(value = "分页查询套餐列表")
    public Result<IPage<SysAiPlan>> list(
            @ApiParam("页码") @RequestParam(defaultValue = "1") int pageNum,
            @ApiParam("每页数量") @RequestParam(defaultValue = "10") int pageSize) {
        return Result.success(planService.listPlans(pageNum, pageSize));
    }

    @PostMapping("/add")
    @RequiresPermission("system:plan:list")
    @ApiOperation(value = "新增套餐")
    public Result<Void> add(@RequestBody SysAiPlan plan) {
        planService.addPlan(plan);
        return Result.success();
    }

    @PutMapping("/update")
    @RequiresPermission("system:plan:list")
    @ApiOperation(value = "更新套餐")
    public Result<Void> update(@RequestBody SysAiPlan plan) {
        planService.updatePlan(plan);
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    @RequiresPermission("system:plan:list")
    @ApiOperation(value = "删除套餐")
    public Result<Void> delete(@ApiParam("套餐ID") @PathVariable Long id) {
        planService.deletePlan(id);
        return Result.success();
    }

    @PutMapping("/status/{id}/{status}")
    @RequiresPermission("system:plan:list")
    @ApiOperation(value = "启停套餐")
    public Result<Void> changeStatus(
            @ApiParam("套餐ID") @PathVariable Long id,
            @ApiParam("状态(0停用 1正常)") @PathVariable String status) {
        planService.changeStatus(id, status);
        return Result.success();
    }

    @GetMapping("/user/{userId}")
    @RequiresPermission("system:plan:list")
    @ApiOperation(value = "查询用户套餐信息")
    public Result<SysUserPlan> getUserPlan(@ApiParam("用户ID") @PathVariable Long userId) {
        return Result.success(planService.getUserPlan(userId));
    }
}
