package com.zhiron.maas.ai.rbac.aspect;

import com.zhiron.maas.ai.auth.entity.LoginUser;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.exception.BizException;
import com.zhiron.maas.ai.rbac.annotation.RequiresPermission;
import com.zhiron.maas.ai.rbac.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Set;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class PermissionAspect {

    private static final String ADMIN_ROLE = "admin";

    private final PermissionService permissionService;

    @Around("@annotation(requiresPermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, RequiresPermission requiresPermission) throws Throwable {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        // admin角色直接放行
        Set<String> roles = loginUser.getRoles();
        if (roles != null && roles.contains(ADMIN_ROLE)) {
            return joinPoint.proceed();
        }

        // 校验权限
        String requiredPerm = requiresPermission.value();
        Set<String> permissions = permissionService.getUserPermissions(loginUser.getUserId());
        if (permissions == null || !permissions.contains(requiredPerm)) {
            log.warn("用户[{}]无权限[{}]", loginUser.getUsername(), requiredPerm);
            throw new BizException(ResultCode.FORBIDDEN);
        }

        return joinPoint.proceed();
    }
}
