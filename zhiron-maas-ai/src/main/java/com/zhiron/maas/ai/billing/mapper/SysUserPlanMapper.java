package com.zhiron.maas.ai.billing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zhiron.maas.ai.billing.entity.SysUserPlan;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SysUserPlanMapper extends BaseMapper<SysUserPlan> {

    @Update("UPDATE sys_user_plan SET used_quota = used_quota + #{tokens} WHERE user_id = #{userId} AND status = '1'")
    int deductQuota(@Param("userId") Long userId, @Param("tokens") Long tokens);
}
