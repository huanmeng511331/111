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
}
