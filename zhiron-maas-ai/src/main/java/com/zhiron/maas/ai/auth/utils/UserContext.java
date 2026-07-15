package com.zhiron.maas.ai.auth.utils;

import com.zhiron.maas.ai.auth.entity.LoginUser;

import java.util.Collections;

/**
 * 用户上下文 — 基于ThreadLocal存储当前登录用户
 */
public class UserContext {

    private static final ThreadLocal<LoginUser> USER_HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        USER_HOLDER.set(user);
    }

    public static LoginUser get() {
        return USER_HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser user = get();
        return user != null ? user.getUserId() : null;
    }

    public static String getUsername() {
        LoginUser user = get();
        return user != null ? user.getUsername() : null;
    }

    public static void setUserId(Long userId) {
        LoginUser user = LoginUser.builder()
                .userId(userId)
                .roles(Collections.emptySet())
                .permissions(Collections.emptySet())
                .build();
        set(user);
    }

    public static void remove() {
        USER_HOLDER.remove();
    }
}
