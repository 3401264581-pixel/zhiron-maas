package com.zhiron.maas.ai.rbac.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zhiron.maas.ai.rbac.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 根据用户ID查询权限标识集合
     * 关联链: sys_user -> sys_user_role -> sys_role -> sys_role_menu -> sys_menu.perms
     */
    Set<String> selectPermsByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID查询角色标识集合
     */
    Set<String> selectRoleKeysByUserId(@Param("userId") Long userId);
}
