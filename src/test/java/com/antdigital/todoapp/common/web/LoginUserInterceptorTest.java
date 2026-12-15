package com.antdigital.todoapp.common.web;

import com.antdigital.todoapp.common.constant.CommonResultCodeEnum;
import com.antdigital.todoapp.common.constant.LoginConstants;
import com.antdigital.todoapp.common.constant.TraceConstants;
import com.antdigital.todoapp.common.context.LoginUserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link LoginUserInterceptor} 单元测试
 *
 * <p>覆盖场景：X-User-Id 缺失返回 401（应用侧兜底）、登录态与 traceId 写入上下文/MDC、
 * traceId 缺失自动生成、afterCompletion 清理 ThreadLocal 与 MDC。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
class LoginUserInterceptorTest {

    private static final String TEST_URI = "/api/todo/items";

    private LoginUserInterceptor loginUserInterceptor;

    @BeforeEach
    void setUp() {
        loginUserInterceptor = new LoginUserInterceptor(new ObjectMapper());
    }

    @AfterEach
    void tearDown() {
        LoginUserContext.clear();
        MDC.clear();
    }

    // ==================== preHandle 测试 ====================

    @Test
    void should_return401AndCleanMdc_when_userIdHeaderIsMissing() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", TEST_URI);
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        boolean allowed = loginUserInterceptor.preHandle(request, response, new Object());

        // Assert
        assertThat(allowed).isFalse();
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_JSON_VALUE);
        assertThat(response.getContentAsString(StandardCharsets.UTF_8))
                .contains(CommonResultCodeEnum.PARAM_ERROR.getCode())
                .contains("登录态缺失");
        assertThat(LoginUserContext.getCurrentUserId()).isNull();
        assertThat(MDC.get(TraceConstants.MDC_KEY_TRACE_ID)).isNull();
    }

    @Test
    void should_setContextAndTraceId_when_headersArePresent() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", TEST_URI);
        request.addHeader(LoginConstants.HEADER_USER_ID, "u0001");
        request.addHeader(TraceConstants.HEADER_TRACE_ID, "trace-0001");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        boolean allowed = loginUserInterceptor.preHandle(request, response, new Object());

        // Assert
        assertThat(allowed).isTrue();
        assertThat(LoginUserContext.getCurrentUserId()).isEqualTo("u0001");
        assertThat(MDC.get(TraceConstants.MDC_KEY_TRACE_ID)).isEqualTo("trace-0001");
    }

    @Test
    void should_generateTraceId_when_traceIdHeaderIsMissing() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", TEST_URI);
        request.addHeader(LoginConstants.HEADER_USER_ID, "u0001");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        boolean allowed = loginUserInterceptor.preHandle(request, response, new Object());

        // Assert
        assertThat(allowed).isTrue();
        assertThat(MDC.get(TraceConstants.MDC_KEY_TRACE_ID)).isNotBlank();
    }

    // ==================== afterCompletion 测试 ====================

    @Test
    void should_clearContextAndMdc_when_afterCompletionInvoked() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", TEST_URI);
        request.addHeader(LoginConstants.HEADER_USER_ID, "u0001");
        MockHttpServletResponse response = new MockHttpServletResponse();
        loginUserInterceptor.preHandle(request, response, new Object());

        // Act
        loginUserInterceptor.afterCompletion(request, response, new Object(), null);

        // Assert
        assertThat(LoginUserContext.getCurrentUserId()).isNull();
        assertThat(MDC.get(TraceConstants.MDC_KEY_TRACE_ID)).isNull();
    }
}
