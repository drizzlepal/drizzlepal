package com.drizzlepal.commons.logging;

import java.util.HashSet;
import java.util.Set;

import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

import com.drizzlepal.commons.logging.sink.AsyncLogAppender;

/**
 * 日志分类 Marker 常量：通过 Marker 区分操作日志、接口日志、审计日志等类别， 供 {@link LogUtils} 使用，也供
 * {@link AsyncLogAppender} 按 Marker 路由到不同输出策略。
 */
public final class LogMarkers {

    /** 追踪日志分类名。 */
    public static final String TRACE_NAME = "TRACE";

    /** 审计日志分类名。 */
    public static final String AUDIT_NAME = "AUDIT";

    /** 追踪日志 Marker。 */
    public static final Marker TRACE = MarkerFactory.getMarker(TRACE_NAME);

    /** 审计日志 Marker。 */
    public static final Marker AUDIT = MarkerFactory.getMarker(AUDIT_NAME);

    /** 已知的日志分类名称集合，用于 Marker 类型判断。 */
    private static final Set<String> KNOWN_CATEGORIES = new HashSet<>();

    static {
        KNOWN_CATEGORIES.add(TRACE_NAME);
        KNOWN_CATEGORIES.add(AUDIT_NAME);
    }

    private LogMarkers() {}

    /**
     * 按名称获取（或创建并缓存）自定义分类 Marker。
     */
    public static Marker category(String name) {
        return MarkerFactory.getMarker(name);
    }

    /**
     * 判断给定 Marker 名称是否为已知分类。
     *
     * @param markerName Marker 名称
     * @return 是否为已知分类
     */
    public static boolean isKnownCategory(String markerName) {
        return KNOWN_CATEGORIES.contains(markerName);
    }

}
