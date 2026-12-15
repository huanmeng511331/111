package com.antdigital.todoapp.common.web;

import com.antdigital.todoapp.common.constant.CommonResultCodeEnum;
import com.antdigital.todoapp.common.constant.LoginConstants;
import com.antdigital.todoapp.common.context.LoginUserContext;
import com.antdigital.todoapp.common.model.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 登录态拦截器
 *
 * <p>从内部统一登录网关注入的请求头（X-User-Id）解析用户标识写入请求级上下文；
 * 标识缺失时返回 401（网关统一拦截的应用侧兜底，R04：/api/todo/items 不在白名单）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
@Component
public class LoginUserInterceptor implements HandlerInterceptor {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoginUserInterceptor.class);

    /** 登录态缺失提示信息 */
    private static final String LOGIN_STATE_MISSING_MSG = "登录态缺失，请先登录";

    private final ObjectMapper objectMapper;

    public LoginUserInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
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
            return false;
        }
        LoginUserContext.setUserId(userId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception ex) {
        LoginUserContext.clear();
    }
}
