package com.antdigital.todoapp.common.model;

import com.antdigital.todoapp.common.constant.CommonResultCodeEnum;

/**
 * 通用响应结构（oneapi 出参契约：{code, msg, data}）
 *
 * <p>code = "OK" 表示成功，失败时为对应错误码；失败时 data 为 null。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
public class ApiResponse<T> {

    /** 结果 code，成功为 "OK"，失败为对应错误码 */
    private String code;

    /** 提示信息 */
    private String msg;

    /** 业务数据，失败时为 null */
    private T data;

    /**
     * 构建成功响应
     *
     * @param data 业务数据
     * @param <T>  数据类型
     * @return 成功响应
     */
    public static <T> ApiResponse<T> success(T data) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setCode(CommonResultCodeEnum.OK.getCode());
        response.setMsg(CommonResultCodeEnum.OK.getMsg());
        response.setData(data);
        return response;
    }

    /**
     * 构建失败响应
     *
     * @param code 错误码
     * @param msg  提示信息
     * @param <T>  数据类型
     * @return 失败响应
     */
    public static <T> ApiResponse<T> error(String code, String msg) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setCode(code);
        response.setMsg(msg);
        return response;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return "ApiResponse{code='" + code + "', msg='" + msg + "', data=" + data + "}";
    }
}
