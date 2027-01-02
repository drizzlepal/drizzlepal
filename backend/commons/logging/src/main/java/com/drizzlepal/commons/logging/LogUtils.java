package com.drizzlepal.commons.logging;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.slf4j.LoggerFactory;
import org.slf4j.Marker;

import com.alibaba.fastjson2.JSON;
import com.drizzlepal.commons.logging.sink.AsyncLogAppender;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;

/**
 * 日志工具类：封装带分类 Marker 的日志记录能力。
 *
 * <p>
 * 提供操作日志（{@link #operation}）、接口日志（{@link #interfaceLog}）、审计日志（{@link #audit}）
 * 等分类方法，也提供不带分类的常规日志方法。所有方法默认使用调用方所在类作为 Logger 名称， 方便结合
 * {@link AsyncLogAppender} 的 Marker 路由与滚动文件输出策略。
 */
public final class LogUtils {

    /** 堆栈回溯时需跳过的自身类集合，避免将工具类自身误判为调用方。 */
    private static final Set<Class<?>> SELF_FRAMES = Set.of(LogUtils.class);

    private LogUtils() {}

    /**
     * 记录一条链路追踪日志（INFO 级别，带 TRACE Marker）。
     * 
     * @param startMs 链路追踪开始时间
     */
    public static void trace(long startMs) {
        LogContext.setTraceHappenedAt(startMs);
        log(LogMarkers.TRACE, Level.INFO,
                "Cost {}ms; TraceId: {}; Ip: {}; Method: {}; Path: {}; Status: {}; Ua: {}; Fp: {}; Code: {}; Desc: {}; InterfaceParams {}; DomainParams: {};",
                LogContext.getTraceCostMs().orElseGet(() -> null), LogContext.getTraceId().orElseGet(() -> null),
                LogContext.getRemoteClientIp().orElse("--"),
                LogContext.getHttpMethod().orElse("-"),
                LogContext.getHttpPath().orElse("-"),
                LogContext.getHttpStatus().map(String::valueOf).orElse("-"),
                LogContext.getUserAgent().orElse("-"),
                LogContext.getDeviceId().orElse("-"),
                LogContext.getInterfaceCode().orElseGet(() -> null),
                LogContext.getInterfaceDesc().orElseGet(() -> null),
                LogContext.getInterfaceParams().orElseGet(() -> null),
                LogContext.getDomainTraceParams().orElseGet(() -> null));
    }

    /**
     * 将对象序列化为 JSON 字符串，供日志输出使用。
     *
     * <p>
     * JSON 序列化能力收敛在日志模块内，其他模块通过本方法输出结构化日志，避免直接依赖具体 JSON 实现。
     * </p>
     *
     * @param value 待序列化的对象
     * @return JSON 字符串
     */
    public static String toJson(Object value) {
        return JSON.toJSONString(value);
    }

    /** 记录一条审计日志（INFO 级别，带 AUDIT Marker）。 */
    public static void audit(String format, Object... args) {
        log(LogMarkers.AUDIT, Level.INFO, "安全审计日志：{}", String.format(format, args));
    }

    /**
     * 记录一条结构化认证审计日志（INFO 级别，带 AUDIT Marker）。
     *
     * <p>
     * 按「事件类型|JSON 载荷」约定输出，供 {@code AuditLogOutputStrategy} 按第一个 {@code |} 分隔
     * 解析事件类型与载荷。载荷中 {@code null} 值会被 {@code fastjson2} 序列化为
     * {@code null}，不做额外过滤。
     * </p>
     *
     * @param eventType 事件类型（LOGIN_SUCCESS/LOGIN_FAIL/LOGIN_LOCKED/LOGOUT/LOGOUT_ALL/REFRESH_REJECT）
     * @param payload   载荷映射（identifier/userId/username/sessionId/terminal/deviceId/clientIp/userAgent/reason）
     */
    public static void audit(String eventType, Map<String, Object> payload) {
        // 审计事件类型与载荷写入 MDC，供 AsyncLogAppender worker 线程通过 LogContext 读取，
        // 避免从消息字符串解析（前缀/分隔符干扰）。
        LogContext.setAuditEventType(eventType);
        LogContext.setAuditPayload(toJson(payload));
        String message = "安全审计日志：" + eventType + "|" + toJson(payload);
        log(LogMarkers.AUDIT, Level.INFO, message);
    }

    /** 记录一条带异常的审计日志（ERROR 级别，带 AUDIT Marker）。 */
    public static void audit(Throwable throwable, String format, Object... args) {
        log(LogMarkers.AUDIT, Level.ERROR, throwable, "安全审计日志：{}", String.format(format, args));
    }

    /** 记录一条常规 DEBUG 日志（无 Marker）。 */
    public static void debug(String format, Object... args) {
        log(null, Level.DEBUG, null, format, args);
    }

    /** 记录一条常规 INFO 日志（无 Marker）。 */
    public static void info(String format, Object... args) {
        log(null, Level.INFO, null, format, args);
    }

    /** 记录一条常规 WARN 日志（无 Marker）。 */
    public static void warn(String format, Object... args) {
        log(null, Level.WARN, null, format, args);
    }

    /** 记录一条常规 ERROR 日志（无 Marker）。 */
    public static void error(String format, Object... args) {
        log(null, Level.ERROR, null, format, args);
    }

    /** 记录一条带异常的常规 ERROR 日志（无 Marker）。 */
    public static void error(Throwable throwable, String format, Object... args) {
        log(null, Level.ERROR, throwable, format, args);
    }

    /** 以指定分类 Marker 和级别记录一条日志。 */
    public static void log(Marker marker, Level level, String format, Object... args) {
        log(marker, level, null, format, args);
    }

    private static void log(Marker marker, Level level, Throwable throwable, String format, Object... args) {
        Logger logger = logger();
        if (!logger.isEnabledFor(level)) {
            return;
        }
        logger.log(marker, Logger.FQCN, Level.toLocationAwareLoggerInteger(level), format, args, throwable);
    }

    private static Logger logger() {
        Class<?> caller = callerClass();
        return (Logger) LoggerFactory.getLogger(caller != null ? caller : LogUtils.class);
    }

    private static Class<?> callerClass() {
        return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk(stream -> findCaller(stream));
    }

    private static Class<?> findCaller(Stream<StackWalker.StackFrame> stream) {
        Optional<StackWalker.StackFrame> first = stream
                .filter(frame -> !SELF_FRAMES.contains(frame.getDeclaringClass())).findFirst();
        return first.map(StackWalker.StackFrame::getDeclaringClass).orElseGet(() -> null);
    }

}
