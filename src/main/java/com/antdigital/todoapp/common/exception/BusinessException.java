package com.antdigital.todoapp.common.exception;

/**
 * 业务异常，携带业务错误码与提示信息
 *
 * <p>应用内部推荐异常抛出方式；由全局异常处理器统一转换为出参 {code, msg, data}。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
public class BusinessException extends RuntimeException {

    /** 业务错误码，如 TODO_001 */
    private final String code;

    /**
     * 构造业务异常
     *
     * @param code 业务错误码
     * @param msg  提示信息
     */
    public BusinessException(String code, String msg) {
        super(msg);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    /**
     * 获取提示信息，与 {@link #getMessage()} 等价，供响应出参使用
     *
     * @return 提示信息
     */
    public String getMsg() {
        return getMessage();
    }
}
