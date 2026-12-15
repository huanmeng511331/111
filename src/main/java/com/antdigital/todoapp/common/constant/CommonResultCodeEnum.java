package com.antdigital.todoapp.common.constant;

/**
 * 公共结果码（应用级）
 *
 * <p>遵循 oneapi 出参契约：code = "OK" 表示成功，失败时为对应错误码；
 * 参数级错误统一 PARAM_ERROR（框架层公共参数校验失败），模块业务错误走模块码
 * （todo 模块见 TodoResultCodeEnum）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
public enum CommonResultCodeEnum {

    /** 成功 */
    OK("OK", "SUCCESS"),

    /** 参数校验失败（框架层公共参数校验，如 JSR-303 注解校验未通过、请求体不可读） */
    PARAM_ERROR("PARAM_ERROR", "参数校验失败");

    private final String code;

    private final String msg;

    CommonResultCodeEnum(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public String getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }
}
