package com.antdigital.todoapp.common.constant;

/**
 * 日期时间格式常量
 *
 * @author AiWork
 * @date 2026/12/15
 */
public final class DateConstants {

    private DateConstants() {
        throw new IllegalStateException("Utility class");
    }

    /** 前后端统一时间格式（GMT，系分 W01 出参 gmtCreate 格式） */
    public static final String DEFAULT_DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
}
