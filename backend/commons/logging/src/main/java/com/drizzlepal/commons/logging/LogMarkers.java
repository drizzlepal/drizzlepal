package com.drizzlepal.commons.logging;

import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

/**
 * 日志分类 Marker 常量：通过 Marker 区分操作日志、接口日志、审计日志等类别， 供 {@link LogUtils} 使用，也供
 * {@link AsyncLogAppender} 按 Marker 路由到不同输出策略。
 */
public final class LogMarkers {

    /** 操作日志分类名。 */
    public static final String OPERATION_NAME = "OPERATION";

    /** 接口日志分类名。 */
    public static final String INTERFACE_NAME = "INTERFACE";

    /** 审计日志分类名。 */
    public static final String AUDIT_NAME = "AUDIT";

    /** 操作日志 Marker。 */
    public static final Marker OPERATION = MarkerFactory.getMarker(OPERATION_NAME);

    /** 接口日志 Marker。 */
    public static final Marker INTERFACE = MarkerFactory.getMarker(INTERFACE_NAME);

    /** 审计日志 Marker。 */
    public static final Marker AUDIT = MarkerFactory.getMarker(AUDIT_NAME);

    private LogMarkers() {}

    /**
     * 按名称获取（或创建并缓存）自定义分类 Marker。
     */
    public static Marker category(String name) {
        return MarkerFactory.getMarker(name);
    }

}
