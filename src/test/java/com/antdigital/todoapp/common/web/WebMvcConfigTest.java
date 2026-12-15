package com.antdigital.todoapp.common.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link WebMvcConfig} 单元测试
 *
 * <p>覆盖场景：登录态拦截器注册并限定 /api/** 路径。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
class WebMvcConfigTest {

    @Test
    void should_registerLoginInterceptorToApiPaths_when_addInterceptors() {
        // Arrange
        LoginUserInterceptor loginUserInterceptor = new LoginUserInterceptor(new ObjectMapper());
        WebMvcConfig webMvcConfig = new WebMvcConfig(loginUserInterceptor);
        InterceptorRegistry registry = mock(InterceptorRegistry.class);
        InterceptorRegistration registration = mock(InterceptorRegistration.class);
        when(registry.addInterceptor(any())).thenReturn(registration);

        // Act
        webMvcConfig.addInterceptors(registry);

        // Assert
        verify(registry).addInterceptor(loginUserInterceptor);
        verify(registration).addPathPatterns("/api/**");
    }
}
