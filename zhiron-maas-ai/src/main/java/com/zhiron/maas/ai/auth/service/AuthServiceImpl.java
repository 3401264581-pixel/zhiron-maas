package com.zhiron.maas.ai.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiron.maas.ai.auth.dto.ChangePasswordRequest;
import com.zhiron.maas.ai.auth.dto.LoginRequest;
import com.zhiron.maas.ai.auth.dto.LoginResponse;
import com.zhiron.maas.ai.auth.dto.RegisterRequest;
import com.zhiron.maas.ai.auth.dto.UpdateProfileRequest;
import com.zhiron.maas.ai.auth.entity.LoginUser;
import com.zhiron.maas.ai.auth.entity.SysUser;
import com.zhiron.maas.ai.auth.mapper.SysUserMapper;
import com.zhiron.maas.ai.billing.entity.SysUserPlan;
import com.zhiron.maas.ai.billing.mapper.SysUserPlanMapper;
import com.zhiron.maas.ai.auth.utils.JwtUtil;
import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.common.ResultCode;
import com.zhiron.maas.ai.exception.BizException;
import com.zhiron.maas.ai.rbac.entity.SysUserRole;
import com.zhiron.maas.ai.rbac.mapper.SysUserRoleMapper;
import com.zhiron.maas.ai.rbac.service.PermissionService;
import com.zhiron.maas.ai.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String TOKEN_BLACKLIST_PREFIX = "auth:token:blacklist:";

    private final SysUserMapper sysUserMapper;
    private final SysUserPlanMapper sysUserPlanMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final WalletService walletService;
    private final JwtUtil jwtUtil;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PermissionService permissionService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public LoginResponse login(LoginRequest request) {
        // 1. 查询用户
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, request.getUsername())
                        .eq(SysUser::getDelFlag, "0"));

        if (user == null) {
            throw new BizException(ResultCode.LOGIN_FAILED);
        }

        // 2. 校验密码
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BizException(ResultCode.LOGIN_FAILED);
        }

        // 3. 校验状态
        if (!"1".equals(user.getStatus())) {
            throw new BizException(ResultCode.USER_DISABLED);
        }

        // 4. 查询角色和权限
        Set<String> roles = permissionService.getUserRoles(user.getUserId());

        // 5. 生成Token（含角色）
        String token = jwtUtil.generateToken(user.getUserId(), user.getUsername(), roles);

        // 6. 检查套餐到期提醒
        Boolean planExpiringSoon = null;
        String planExpireTime = null;
        SysUserPlan userPlan = sysUserPlanMapper.selectOne(
                new LambdaQueryWrapper<SysUserPlan>()
                        .eq(SysUserPlan::getUserId, user.getUserId())
                        .eq(SysUserPlan::getStatus, "1"));
        if (userPlan != null && userPlan.getExpireTime() != null) {
            planExpireTime = userPlan.getExpireTime().toString();
            if (userPlan.getPlanId() != 1L && userPlan.getExpireTime().isBefore(LocalDateTime.now().plusDays(7))) {
                planExpiringSoon = true;
            }
        }

        // 7. 返回结果
        return LoginResponse.builder()
                .token(token)
                .expiresIn(jwtUtil.getExpiration() / 1000)
                .userId(user.getUserId())
                .username(user.getUsername())
                .nickName(user.getNickName())
                .roles(roles)
                .planExpiringSoon(planExpiringSoon)
                .planExpireTime(planExpireTime)
                .build();
    }

    @Override
    public void register(RegisterRequest request) {
        // 校验密码一致性
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "两次密码不一致");
        }

        // 校验用户名唯一
        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, request.getUsername()));
        if (count > 0) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "用户名已存在");
        }

        // 创建用户
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickName(request.getNickName() != null ? request.getNickName() : request.getUsername());
        user.setEmail(request.getEmail());
        user.setStatus("1");
        user.setDelFlag("0");
        sysUserMapper.insert(user);

        // 分配默认角色（role_id=2，普通用户）
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getUserId());
        userRole.setRoleId(2L);
        sysUserRoleMapper.insert(userRole);

        // 创建初始钱包
        walletService.createWallet(user.getUserId());

        // 绑定免费版套餐（plan_id=1）
        SysUserPlan userPlan = new SysUserPlan();
        userPlan.setUserId(user.getUserId());
        userPlan.setPlanId(1L);
        userPlan.setUsedQuota(0L);
        userPlan.setExpireTime(LocalDateTime.of(2099, 12, 31, 23, 59, 59));
        userPlan.setStatus("1");
        sysUserPlanMapper.insert(userPlan);
    }

    @Override
    public void logout(String token) {
        if (token == null || token.isEmpty()) {
            return;
        }
        // 将Token加入黑名单
        try {
            String key = TOKEN_BLACKLIST_PREFIX + token;
            redisTemplate.opsForValue().set(key, "1", 2, TimeUnit.HOURS);
            log.info("用户登出，Token已加入黑名单");
        } catch (Exception e) {
            log.error("登出处理异常: {}", e.getMessage());
        }
    }

    @Override
    public LoginUser getUserInfo() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    @Override
    public void updateProfile(UpdateProfileRequest request) {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        SysUser user = sysUserMapper.selectById(loginUser.getUserId());
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }

        if (request.getNickName() != null) {
            user.setNickName(request.getNickName());
        }
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        sysUserMapper.updateById(user);
    }

    @Override
    public void changePassword(ChangePasswordRequest request) {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "两次密码不一致");
        }

        SysUser user = sysUserMapper.selectById(loginUser.getUserId());
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BizException(ResultCode.PARAM_ERROR.getCode(), "原密码错误");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        sysUserMapper.updateById(user);
    }
}
