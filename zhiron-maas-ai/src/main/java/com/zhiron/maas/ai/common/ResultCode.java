package com.zhiron.maas.ai.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),
    UNAUTHORIZED(401, "未认证"),
    TOKEN_EXPIRED(401, "Token已过期"),
    TOKEN_INVALID(401, "Token无效"),
    LOGIN_FAILED(401, "用户名或密码错误"),
    USER_DISABLED(401, "用户已停用"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    PARAM_ERROR(400, "参数错误"),
    MODEL_NOT_FOUND(1001, "模型配置不存在"),
    MODEL_DISABLED(1002, "模型已停用"),
    CHAT_FAILED(1003, "AI调用失败"),
    RATE_LIMIT(1004, "请求频率过高"),
    TOKEN_EXCEEDED(1005, "Token额度不足");

    private final int code;
    private final String msg;
}
