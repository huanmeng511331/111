package com.antdigital.todoapp.todo.api.controller;

import com.antdigital.todoapp.common.model.ApiResponse;
import com.antdigital.todoapp.todo.constant.TodoConstants;
import com.antdigital.todoapp.todo.constant.TodoResultCodeEnum;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * todo 模块系统异常兜底处理器（最低优先级）
 *
 * <p>仅处理公共层 GlobalExceptionHandler 未覆盖、且由 todo 模块控制器执行链抛出的未知异常，
 * 统一转 TODO_999，记录 ERROR 级堆栈（不含 SQL 明文参数），不向前端暴露内部细节。</p>
 *
 * <p>作用域经 basePackages 限定在 todo 模块控制器（TodoConstants.MODULE_BASE_PACKAGE）：
 * 框架级异常（405/406 等无处理器上下文的异常）与未来其他模块的异常不进入本兜底，保留各自 HTTP 语义。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
@RestControllerAdvice(basePackages = TodoConstants.MODULE_BASE_PACKAGE)
@Order(Ordered.LOWEST_PRECEDENCE)
public class TodoSystemExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(TodoSystemExceptionHandler.class);

    private final MeterRegistry meterRegistry;

    public TodoSystemExceptionHandler(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /**
     * 未知异常兜底处理（TODO_999）
     *
     * @param e 未知异常
     * @return 失败响应
     */
    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleUnexpectedException(Exception e) {
        LOGGER.error("系统内部异常, errorMessage: {}", e.getMessage(), e);
        // 未知异常按 TODO_999 独立计数（系分 6.5/7.1）；Controller 入口已对业务结果埋点，此处补计兜底路径
        meterRegistry.counter(TodoConstants.METRIC_CREATE_REQUEST, TodoConstants.METRIC_TAG_CODE,
                TodoResultCodeEnum.SYSTEM_ERROR.getCode()).increment();
        return ApiResponse.error(TodoResultCodeEnum.SYSTEM_ERROR.getCode(),
                TodoResultCodeEnum.SYSTEM_ERROR.getMsg());
    }
}
