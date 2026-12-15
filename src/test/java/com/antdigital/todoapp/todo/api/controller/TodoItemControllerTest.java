package com.antdigital.todoapp.todo.api.controller;

import com.antdigital.todoapp.common.constant.CommonResultCodeEnum;
import com.antdigital.todoapp.common.context.LoginUserContext;
import com.antdigital.todoapp.common.exception.BusinessException;
import com.antdigital.todoapp.common.web.GlobalExceptionHandler;
import com.antdigital.todoapp.todo.api.request.TodoItemCreateRequest;
import com.antdigital.todoapp.todo.config.TodoProperties;
import com.antdigital.todoapp.todo.constant.TodoConstants;
import com.antdigital.todoapp.todo.constant.TodoResultCodeEnum;
import com.antdigital.todoapp.todo.service.TodoItemService;
import com.antdigital.todoapp.todo.service.dto.TodoItemCreateResult;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@link TodoItemController} 单元测试（MockMvc standalone 模式）
 *
 * <p>覆盖场景：正常路径、JSR-303 参数校验失败（PARAM_ERROR）、请求体不可读、
 * Service 业务异常错误码路由、应急开关下线、入口指标埋点（调用量/结果码/耗时）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
@ExtendWith(MockitoExtension.class)
class TodoItemControllerTest {

    @Mock
    private TodoItemService todoItemService;

    private TodoProperties todoProperties;

    private MeterRegistry meterRegistry;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        todoProperties = new TodoProperties();
        todoProperties.setCreateEnabled(true);
        meterRegistry = new SimpleMeterRegistry();
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new TodoItemController(todoItemService, todoProperties, meterRegistry))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
        LoginUserContext.setUserId("u0001");
    }

    @AfterEach
    void tearDown() {
        LoginUserContext.clear();
    }

    // ==================== createTodoItem 测试 ====================

    @Test
    void should_returnOk_when_requestIsValid() throws Exception {
        // Arrange
        when(todoItemService.createTodoItem(any(TodoItemCreateRequest.class), eq("u0001")))
                .thenReturn(new TodoItemCreateResult(10001L, LocalDateTime.of(2026, 12, 15, 12, 15, 30)));

        // Act & Assert
        mockMvc.perform(post("/api/todo/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"写周报\",\"description\":\"本周五 18:00 前提交\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CommonResultCodeEnum.OK.getCode()))
                .andExpect(jsonPath("$.msg").value(CommonResultCodeEnum.OK.getMsg()))
                .andExpect(jsonPath("$.data.id").value(10001))
                .andExpect(jsonPath("$.data.gmtCreate").value("2026-12-15 12:15:30"));
        verify(todoItemService, times(1)).createTodoItem(any(TodoItemCreateRequest.class), eq("u0001"));
    }

    @Test
    void should_returnParamError_when_nameIsBlank() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/api/todo/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"description\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CommonResultCodeEnum.PARAM_ERROR.getCode()))
                .andExpect(jsonPath("$.msg").value("事项名称不能为空"));
        verifyNoInteractions(todoItemService);
    }

    @Test
    void should_returnParamError_when_nameExceeds64() throws Exception {
        // Arrange
        String requestBody = "{\"name\":\"" + "a".repeat(TodoConstants.NAME_MAX_LENGTH + 1) + "\"}";

        // Act & Assert
        mockMvc.perform(post("/api/todo/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CommonResultCodeEnum.PARAM_ERROR.getCode()))
                .andExpect(jsonPath("$.msg").value("事项名称不能超过64字符"));
        verifyNoInteractions(todoItemService);
    }

    @Test
    void should_returnParamError_when_descriptionExceeds512() throws Exception {
        // Arrange
        String requestBody = "{\"name\":\"写周报\",\"description\":\""
                + "a".repeat(TodoConstants.DESCRIPTION_MAX_LENGTH + 1) + "\"}";

        // Act & Assert
        mockMvc.perform(post("/api/todo/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CommonResultCodeEnum.PARAM_ERROR.getCode()))
                .andExpect(jsonPath("$.msg").value("事项描述不能超过512字符"));
        verifyNoInteractions(todoItemService);
    }

    @Test
    void should_returnParamError_when_requestBodyIsNotReadableJson() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/api/todo/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CommonResultCodeEnum.PARAM_ERROR.getCode()));
        verifyNoInteractions(todoItemService);
    }

    @Test
    void should_returnTodo999_when_serviceThrowsSystemError() throws Exception {
        // Arrange
        when(todoItemService.createTodoItem(any(TodoItemCreateRequest.class), eq("u0001")))
                .thenThrow(new BusinessException(TodoResultCodeEnum.SYSTEM_ERROR.getCode(),
                        TodoResultCodeEnum.SYSTEM_ERROR.getMsg()));

        // Act & Assert
        mockMvc.perform(post("/api/todo/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"写周报\",\"description\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(TodoResultCodeEnum.SYSTEM_ERROR.getCode()));
    }

    @Test
    void should_returnTodo999_when_createSwitchIsDisabled() throws Exception {
        // Arrange
        todoProperties.setCreateEnabled(false);

        // Act & Assert
        mockMvc.perform(post("/api/todo/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"写周报\",\"description\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(TodoResultCodeEnum.SYSTEM_ERROR.getCode()))
                .andExpect(jsonPath("$.msg").value("待办创建功能已临时下线"));
        verifyNoInteractions(todoItemService);
    }

    @Test
    void should_recordOkMetrics_when_createSucceeds() throws Exception {
        // Arrange
        when(todoItemService.createTodoItem(any(TodoItemCreateRequest.class), eq("u0001")))
                .thenReturn(new TodoItemCreateResult(10001L, LocalDateTime.of(2026, 12, 15, 12, 15, 30)));

        // Act
        mockMvc.perform(post("/api/todo/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"写周报\",\"description\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(CommonResultCodeEnum.OK.getCode()));

        // Assert
        assertThat(meterRegistry.get(TodoConstants.METRIC_CREATE_REQUEST)
                .tag(TodoConstants.METRIC_TAG_CODE, CommonResultCodeEnum.OK.getCode())
                .counter().count()).isEqualTo(1.0);
        assertThat(meterRegistry.get(TodoConstants.METRIC_CREATE_REQUEST_DURATION)
                .timer().count()).isEqualTo(1L);
    }

    @Test
    void should_recordTodo999Metric_when_createSwitchIsDisabled() throws Exception {
        // Arrange
        todoProperties.setCreateEnabled(false);

        // Act
        mockMvc.perform(post("/api/todo/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"写周报\",\"description\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(TodoResultCodeEnum.SYSTEM_ERROR.getCode()));

        // Assert
        assertThat(meterRegistry.get(TodoConstants.METRIC_CREATE_REQUEST)
                .tag(TodoConstants.METRIC_TAG_CODE, TodoResultCodeEnum.SYSTEM_ERROR.getCode())
                .counter().count()).isEqualTo(1.0);
    }
}
