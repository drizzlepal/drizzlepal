package com.drizzlepal.commons.logging;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.slf4j.LoggerFactory;
import org.slf4j.Marker;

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

    private static final Set<Class<?>> SELF_FRAMES = Set.of(LogUtils.class);

    private LogUtils() {}

    /** 记录一条操作日志（INFO 级别，带 OPERATION Marker）。 */
    public static void operation(String format, Object... args) {
        log(LogMarkers.OPERATION, Level.INFO, null, format, args);
    }

    /** 记录一条带异常的操作日志（ERROR 级别，带 OPERATION Marker）。 */
    public static void operation(Throwable throwable, String format, Object... args) {
        log(LogMarkers.OPERATION, Level.ERROR, throwable, format, args);
    }

    /** 记录一条接口日志（INFO 级别，带 INTERFACE Marker）。 */
    public static void interfaceLog(String format, Object... args) {
        log(LogMarkers.INTERFACE, Level.INFO, null, format, args);
    }

    /** 记录一条带异常的接口日志（ERROR 级别，带 INTERFACE Marker）。 */
    public static void interfaceLog(Throwable throwable, String format, Object... args) {
        log(LogMarkers.INTERFACE, Level.ERROR, throwable, format, args);
    }

    /** 记录一条审计日志（INFO 级别，带 AUDIT Marker）。 */
    public static void audit(String format, Object... args) {
        log(LogMarkers.AUDIT, Level.INFO, null, format, args);
    }

    /** 记录一条带异常的审计日志（ERROR 级别，带 AUDIT Marker）。 */
    public static void audit(Throwable throwable, String format, Object... args) {
        log(LogMarkers.AUDIT, Level.ERROR, throwable, format, args);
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
        return first.map(StackWalker.StackFrame::getDeclaringClass).orElse(null);
    }

}
