package com.drizzlepal.commons.logging;

import java.util.UUID;
import java.util.function.Supplier;

import org.slf4j.MDC;

/**
 * 通用链路追踪标识（traceId）工具：基于 SLF4J MDC 维护当前线程的 traceId， 供日志 Appender 通过
 * {@code %X{traceId}} 输出，实现一次请求（或一次业务事务）内所有日志的关联。
 * <p>
 * 典型用法：
 * <ul>
 * <li>Web 请求：由 {@code com.drizzlepal.commons.filter.web.TraceIdFilter}
 * 自动接管，读取请求头 {@code X-Trace-Id}（缺省自动生成），请求结束自动清理；</li>
 * <li>消息消费、定时任务等非 Web 场景：先用 {@link #getOrCreate()} 或 {@link #put(String)} 设置，
 * 结束后调用 {@link #clear()}；也可用 {@link #withTraceId(String, Runnable)}
 * 包裹执行并在结束后自动恢复；</li>
 * <li>手动生成新 traceId：{@link #generate()}。</li>
 * </ul>
 */
public final class TraceId {

    /** MDC 中的键名，日志 pattern 中通过 {@code %X{traceId}} 引用。 */
    public static final String KEY = "traceId";

    /** HTTP 请求头名称，用于链路上游透传或回写响应。 */
    public static final String HTTP_HEADER = "X-Trace-Id";

    private TraceId() {}

    /** 获取当前线程的 traceId，未设置时返回 {@code null}。 */
    public static String get() {
        return MDC.get(KEY);
    }

    /**
     * 设置当前线程的 traceId（空值忽略），返回实际生效的 traceId。
     */
    public static String put(String traceId) {
        if (isBlank(traceId)) {
            return null;
        }
        MDC.put(KEY, traceId);
        return traceId;
    }

    /**
     * 获取当前线程的 traceId，若未设置则生成一个并写入 MDC 后返回。
     */
    public static String getOrCreate() {
        String existing = get();
        if (!isBlank(existing)) {
            return existing;
        }
        return put(generate());
    }

    /**
     * 优先使用候选 traceId（如请求头透传值），为空时回退到 {@link #getOrCreate()}。
     */
    public static String getOrCreate(String candidate) {
        if (!isBlank(candidate)) {
            return put(candidate);
        }
        return getOrCreate();
    }

    /** 移除当前线程的 traceId。 */
    public static void clear() {
        MDC.remove(KEY);
    }

    /**
     * 生成一个新的 traceId（32 位无连字符 UUID），用于跨线程、跨服务传递时自定义生成规则。
     */
    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 在指定 traceId 上下文内执行操作，执行结束后恢复调用前的 traceId（没有则清空）。
     */
    public static <T> T withTraceId(String traceId, Supplier<T> action) {
        String previous = get();
        put(traceId);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                clear();
            } else {
                put(previous);
            }
        }
    }

    /**
     * 在指定 traceId 上下文内执行操作，执行结束后恢复调用前的 traceId（没有则清空）。
     */
    public static void withTraceId(String traceId, Runnable action) {
        withTraceId(traceId, () -> {
            action.run();
            return null;
        });
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

}
