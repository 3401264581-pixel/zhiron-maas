package com.zhiron.maas.ai.auth.controller;

import com.zhiron.maas.ai.auth.dto.*;
import com.zhiron.maas.ai.auth.entity.LoginUser;
import com.zhiron.maas.ai.auth.service.AuthService;
import com.zhiron.maas.ai.common.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Api(tags = "用户认证接口")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @ApiOperation(value = "用户登录", notes = "用户名密码登录，返回JWT Token")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return Result.success(response);
    }

    @PostMapping("/register")
    @ApiOperation(value = "用户注册", notes = "注册新用户，默认分配免费版套餐")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.success();
    }

    @GetMapping("/info")
    @ApiOperation(value = "获取当前用户信息", notes = "需要在Header中携带Bearer Token")
    public Result<LoginUser> info() {
        LoginUser user = authService.getUserInfo();
        return Result.success(user);
    }

    @PostMapping("/logout")
    @ApiOperation(value = "用户登出", notes = "Token加入黑名单")
    public Result<Void> logout(HttpServletRequest request) {
        String token = resolveToken(request);
        authService.logout(token);
        return Result.success();
    }

    @GetMapping("/profile")
    @ApiOperation(value = "获取个人信息", notes = "获取当前登录用户的详细信息")
    public Result<LoginUser> getProfile() {
        LoginUser user = authService.getUserInfo();
        return Result.success(user);
    }

    @PutMapping("/profile")
    @ApiOperation(value = "更新个人信息", notes = "修改昵称、邮箱、手机号")
    public Result<Void> updateProfile(@RequestBody UpdateProfileRequest request) {
        authService.updateProfile(request);
        return Result.success();
    }

    @PutMapping("/password")
    @ApiOperation(value = "修改密码", notes = "修改当前用户密码")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return Result.success();
    }

    /**
     * 从Header中解析Token
     */
    private String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
