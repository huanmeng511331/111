package com.antdigital.todoapp.todo.api.controller;

import com.antdigital.todoapp.common.model.ApiResponse;
import com.antdigital.todoapp.todo.constant.TodoResultCodeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * todo 模块系统异常兜底处理器（最低优先级）
 *
 * <p>仅处理公共层 GlobalExceptionHandler 未覆盖的未知异常，统一转 TODO_999，
 * 记录 ERROR 级堆栈（不含 SQL 明文参数），不向前端暴露内部细节。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class TodoSystemExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(TodoSystemExceptionHandler.class);

    /**
     * 未知异常兜底处理（TODO_999）
     *
     * @param e 未知异常
     * @return 失败响应
     */
    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleUnexpectedException(Exception e) {
        LOGGER.error("系统内部异常, errorMessage: {}", e.getMessage(), e);
        return ApiResponse.error(TodoResultCodeEnum.SYSTEM_ERROR.getCode(),
                TodoResultCodeEnum.SYSTEM_ERROR.getMsg());
    }
}
