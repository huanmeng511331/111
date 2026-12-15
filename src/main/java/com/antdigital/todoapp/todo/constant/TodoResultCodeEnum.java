package com.antdigital.todoapp.todo.constant;

/**
 * todo 模块错误码（模块码 TODO，错误码段 TODO_001 ~ TODO_099，兜底 TODO_999）
 *
 * @author AiWork
 * @date 2026/12/15
 */
public enum TodoResultCodeEnum {

    /** 名称缺失或纯空白（R01） */
    NAME_BLANK("TODO_001", "事项名称不能为空"),

    /** 名称超过 64 字符（R02） */
    NAME_TOO_LONG("TODO_002", "事项名称不能超过64字符"),

    /** 描述超过 512 字符（R03） */
    DESCRIPTION_TOO_LONG("TODO_003", "事项描述不能超过512字符"),

    /** 系统内部异常（含数据库不可用），兜底错误码 */
    SYSTEM_ERROR("TODO_999", "系统内部异常，请稍后重试");

    private final String code;

    private final String msg;

    TodoResultCodeEnum(String code, String msg) {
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
