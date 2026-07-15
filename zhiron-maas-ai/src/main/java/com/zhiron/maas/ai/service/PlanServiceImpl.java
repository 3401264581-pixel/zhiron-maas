package com.zhiron.maas.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zhiron.maas.ai.billing.entity.SysAiPlan;
import com.zhiron.maas.ai.billing.entity.SysUserPlan;
import com.zhiron.maas.ai.billing.mapper.SysAiPlanMapper;
import com.zhiron.maas.ai.billing.mapper.SysUserPlanMapper;
import com.zhiron.maas.ai.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlanServiceImpl extends ServiceImpl<SysAiPlanMapper, SysAiPlan> implements PlanService {

    private final SysUserPlanMapper sysUserPlanMapper;

    @Override
    public IPage<SysAiPlan> listPlans(int pageNum, int pageSize) {
        LambdaQueryWrapper<SysAiPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(SysAiPlan::getPlanId);
        return this.page(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addPlan(SysAiPlan plan) {
        this.save(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePlan(SysAiPlan plan) {
        if (plan.getPlanId() == null) {
            throw new BizException("套餐ID不能为空");
        }
        this.updateById(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePlan(Long id) {
        this.removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, String status) {
        SysAiPlan plan = this.getById(id);
        if (plan == null) {
            throw new BizException("套餐不存在");
        }
        plan.setStatus(status);
        this.updateById(plan);
    }

    @Override
    public SysUserPlan getUserPlan(Long userId) {
        return sysUserPlanMapper.selectOne(
                new LambdaQueryWrapper<SysUserPlan>()
                        .eq(SysUserPlan::getUserId, userId)
                        .eq(SysUserPlan::getStatus, "1"));
    }
}
