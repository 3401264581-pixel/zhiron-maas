package com.zhiron.maas.ai.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.zhiron.maas.ai.billing.entity.SysAiPlan;
import com.zhiron.maas.ai.billing.entity.SysUserPlan;

public interface PlanService extends IService<SysAiPlan> {

    IPage<SysAiPlan> listPlans(int pageNum, int pageSize);

    void addPlan(SysAiPlan plan);

    void updatePlan(SysAiPlan plan);

    void deletePlan(Long id);

    void changeStatus(Long id, String status);

    SysUserPlan getUserPlan(Long userId);
}
