package com.antdigital.todoapp.common.web;

import com.antdigital.todoapp.common.constant.CommonResultCodeEnum;
import com.antdigital.todoapp.common.exception.BusinessException;
import com.antdigital.todoapp.common.model.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器（公共层，最高优先级）
 *
 * <p>处理业务异常（BusinessException，按其携带错误码出参）、JSR-303 参数校验失败
 * 与请求体不可读（统一 PARAM_ERROR）；未知异常由模块级兜底处理器处理。
 * 业务错误以 HTTP 200 + 出参 code 承载（oneapi 契约）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 请求体不可读提示信息 */
    private static final String REQUEST_BODY_INVALID_MSG = "请求体格式错误";

    /**
     * 业务异常处理
     *
     * @param e 业务异常
     * @return 失败响应（code 为业务错误码）
     */
    @ExceptionHandler(BusinessException.class)
    public ApiResponse<Void> handleBusinessException(BusinessException e) {
        if (LOGGER.isWarnEnabled()) {
            LOGGER.warn("业务处理失败, code: {}, msg: {}", e.getCode(), e.getMessage());
        }
        return ApiResponse.error(e.getCode(), e.getMsg());
    }

    /**
     * JSR-303 参数校验失败处理（PARAM_ERROR，取第一条字段校验错误提示）
     *
     * @param e 参数校验异常
     * @return 失败响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<Void> handleMethodArgumentNotValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse(CommonResultCodeEnum.PARAM_ERROR.getMsg());
        if (LOGGER.isWarnEnabled()) {
            LOGGER.warn("参数校验失败, msg: {}", msg);
        }
        return ApiResponse.error(CommonResultCodeEnum.PARAM_ERROR.getCode(), msg);
    }

    /**
     * 请求体不可读处理（非法 JSON，PARAM_ERROR）
     *
     * @param e 请求体解析异常
     * @return 失败响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ApiResponse<Void> handleHttpMessageNotReadable(HttpMessageNotReadableException e) {
        if (LOGGER.isWarnEnabled()) {
            LOGGER.warn("请求体解析失败, msg: {}", e.getMessage());
        }
        return ApiResponse.error(CommonResultCodeEnum.PARAM_ERROR.getCode(), REQUEST_BODY_INVALID_MSG);
    }
}
