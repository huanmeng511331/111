package com.antdigital.todoapp.common.context;

/**
 * 登录用户上下文（基于 ThreadLocal，请求级）
 *
 * <p>userId 由内部统一登录网关注入请求头，经 LoginUserInterceptor 解析后写入本上下文；
 * 业务代码只允许从本上下文读取用户标识，禁止从请求参数读取（水平权限约束 R04）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
public final class LoginUserContext {

    private static final ThreadLocal<String> USER_ID_HOLDER = new ThreadLocal<>();

    private LoginUserContext() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 设置当前请求的登录用户标识（仅供登录态拦截器调用）
     *
     * @param userId 登录用户标识
     */
    public static void setUserId(String userId) {
        USER_ID_HOLDER.set(userId);
    }

    /**
     * 获取当前请求的登录用户标识
     *
     * @return 登录用户标识；拦截器未注入时返回 null
     */
    public static String getCurrentUserId() {
        return USER_ID_HOLDER.get();
    }

    /**
     * 清理上下文，防止线程复用导致用户标识串扰（仅供拦截器请求结束时调用）
     */
    public static void clear() {
        USER_ID_HOLDER.remove();
    }
}
