package com.antdigital.todoapp.common.web;

import com.antdigital.todoapp.common.constant.CommonResultCodeEnum;
import com.antdigital.todoapp.common.constant.LoginConstants;
import com.antdigital.todoapp.common.constant.TraceConstants;
import com.antdigital.todoapp.common.context.LoginUserContext;
import com.antdigital.todoapp.common.model.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录态拦截器
 *
 * <p>从内部统一登录网关注入的请求头（X-User-Id）解析用户标识写入请求级上下文；
 * 标识缺失时返回 401（网关统一拦截的应用侧兜底，R04：/api/todo/items 不在白名单）。
 * 同时将网关注入的链路追踪标识（X-Trace-Id）写入 MDC，缺失时自行生成，供日志按 traceId 串联（系分 6.5/7.1）。</p>
 *
 * <p><b>部署约束</b>：生产必须经由内部统一登录网关访问本应用，网关需剥离客户端伪造的
 * X-User-Id / X-Trace-Id 同名请求头（仅信任网关注入值，防绕过网关直连伪造身份）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
@Component
public class LoginUserInterceptor implements HandlerInterceptor {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoginUserInterceptor.class);

    /** 登录态缺失提示信息 */
    private static final String LOGIN_STATE_MISSING_MSG = "登录态缺失，请先登录";

    /** 网关注入 traceId 的最大长度（超出截断） */
    private static final int TRACE_ID_MAX_LENGTH = 64;

    private final ObjectMapper objectMapper;

    public LoginUserInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        MDC.put(TraceConstants.MDC_KEY_TRACE_ID, resolveTraceId(request));
        String userId = request.getHeader(LoginConstants.HEADER_USER_ID);
        if (userId == null || userId.isBlank()) {
            // 未携带用户标识直接拒绝，不进入业务（网关 401 拦截的应用侧兜底）
            if (LOGGER.isInfoEnabled()) {
                LOGGER.info("请求未携带登录用户标识, uri: {}", request.getRequestURI());
            }
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(objectMapper.writeValueAsString(
                    ApiResponse.error(CommonResultCodeEnum.PARAM_ERROR.getCode(), LOGIN_STATE_MISSING_MSG)));
            // preHandle 返回 false 时 Spring 不回调 afterCompletion，需就地清理 MDC，防线程复用串扰
            MDC.remove(TraceConstants.MDC_KEY_TRACE_ID);
            return false;
        }
        LoginUserContext.setUserId(userId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception ex) {
        LoginUserContext.clear();
        MDC.remove(TraceConstants.MDC_KEY_TRACE_ID);
    }

    /**
     * 解析链路追踪标识：优先取网关注入的 X-Trace-Id，缺失时应用侧生成
     *
     * @param request 当前请求
     * @return traceId（非空）
     */
    private String resolveTraceId(HttpServletRequest request) {
        String traceId = request.getHeader(TraceConstants.HEADER_TRACE_ID);
        if (traceId == null || traceId.isBlank()) {
            return UUID.randomUUID().toString().replace("-", "");
        }
        if (traceId.length() > TRACE_ID_MAX_LENGTH) {
            return traceId.substring(0, TRACE_ID_MAX_LENGTH);
        }
        return traceId;
    }
}
