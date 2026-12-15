package com.antdigital.todoapp.todo.constant;

/**
 * todo 模块常量
 *
 * @author AiWork
 * @date 2026/12/15
 */
public final class TodoConstants {

    private TodoConstants() {
        throw new IllegalStateException("Utility class");
    }

    /** 事项名称最大长度（业务规则 R02） */
    public static final int NAME_MAX_LENGTH = 64;

    /** 事项描述最大长度（业务规则 R03） */
    public static final int DESCRIPTION_MAX_LENGTH = 512;

    /** 日志中事项描述摘要长度（不落全文，仅前 16 字符） */
    public static final int DESCRIPTION_LOG_SUMMARY_LENGTH = 16;

    /** 插入成功影响行数 */
    public static final int INSERT_SUCCESS_ROWS = 1;

    /** todo 模块基础包（模块级兜底异常处理器作用域限定，避免吞掉框架异常与其他模块异常） */
    public static final String MODULE_BASE_PACKAGE = "com.antdigital.todoapp.todo";

    /** 创建接口调用量指标名（Counter，tag code = 处理结果码，TODO_999 可独立计数；系分 6.5/7.1） */
    public static final String METRIC_CREATE_REQUEST = "todo.create.request";

    /** 创建接口耗时指标名（Timer，供 P95 耗时观测） */
    public static final String METRIC_CREATE_REQUEST_DURATION = "todo.create.request.duration";

    /** 指标结果码 tag 名 */
    public static final String METRIC_TAG_CODE = "code";
}
