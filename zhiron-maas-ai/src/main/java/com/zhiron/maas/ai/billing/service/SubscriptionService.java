package com.zhiron.maas.ai.billing.service;

import com.zhiron.maas.ai.billing.vo.PlanVO;

import java.util.List;

/**
 * 套餐订阅服务
 */
public interface SubscriptionService {

    /**
     * 获取所有可用套餐列表
     */
    List<PlanVO> listAvailablePlans();

    /**
     * 用户订阅/升级套餐
     * @param planId 目标套餐ID
     * @return 订购结果信息
     */
    String subscribe(Long planId);

    /**
     * 获取用户当前套餐信息
     */
    PlanVO getUserCurrentPlan();
}
