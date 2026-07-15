package com.zhiron.maas.ai.billing.controller;

import com.zhiron.maas.ai.billing.service.SubscriptionService;
import com.zhiron.maas.ai.billing.vo.PlanVO;
import com.zhiron.maas.ai.common.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai/plan")
@RequiredArgsConstructor
@Api(tags = "套餐订阅接口")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping("/available")
    @ApiOperation("获取可用套餐列表")
    public Result<List<PlanVO>> listAvailablePlans() {
        return Result.success(subscriptionService.listAvailablePlans());
    }

    @PostMapping("/subscribe")
    @ApiOperation("订阅/升级套餐")
    public Result<String> subscribe(@RequestParam Long planId) {
        String message = subscriptionService.subscribe(planId);
        return Result.success(message);
    }

    @GetMapping("/current")
    @ApiOperation("获取用户当前套餐")
    public Result<PlanVO> getUserCurrentPlan() {
        return Result.success(subscriptionService.getUserCurrentPlan());
    }
}
