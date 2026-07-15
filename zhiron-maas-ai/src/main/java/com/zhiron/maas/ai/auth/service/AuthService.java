package com.zhiron.maas.ai.auth.service;

import com.zhiron.maas.ai.auth.dto.*;
import com.zhiron.maas.ai.auth.entity.LoginUser;

public interface AuthService {

    /**
     * 用户登录
     */
    LoginResponse login(LoginRequest request);

    /**
     * 用户注册
     */
    void register(RegisterRequest request);

    /**
     * 用户登出
     */
    void logout(String token);

    /**
     * 获取当前用户信息
     */
    LoginUser getUserInfo();

    /**
     * 更新个人信息
     */
    void updateProfile(UpdateProfileRequest request);

    /**
     * 修改密码
     */
    void changePassword(ChangePasswordRequest request);
}
