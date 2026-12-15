package com.antdigital.todoapp.common.constant;

/**
 * 链路追踪相关常量
 *
 * <p>traceId 由内部统一登录网关注入请求头；缺失时应用侧自行生成，
 * 写入 MDC 供日志按 traceId 串联（系分 6.5/7.1）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
public final class TraceConstants {

    private TraceConstants() {
        throw new IllegalStateException("Utility class");
    }

    /** 内部统一网关注入的链路追踪请求头 */
    public static final String HEADER_TRACE_ID = "X-Trace-Id";

    /** 日志 MDC 中的链路追踪标识键 */
    public static final String MDC_KEY_TRACE_ID = "traceId";
}
