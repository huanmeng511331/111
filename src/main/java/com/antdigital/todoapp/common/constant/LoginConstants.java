package com.antdigital.todoapp.common.constant;

/**
 * 登录态相关常量
 *
 * @author AiWork
 * @date 2026/12/15
 */
public final class LoginConstants {

    private LoginConstants() {
        throw new IllegalStateException("Utility class");
    }

    /** 内部统一登录网关注入的用户标识请求头 */
    public static final String HEADER_USER_ID = "X-User-Id";
}
