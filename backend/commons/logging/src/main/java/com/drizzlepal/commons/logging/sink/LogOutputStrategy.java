package com.drizzlepal.commons.logging.sink;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Context;

/**
 * 日志输出策略 SPI：决定日志事件最终写到哪里、以何种格式。
 *
 * <p>
 * 内置文件策略 {@link FileLogOutputStrategy} 默认使用；消息中间件、数据库等扩展策略由各模块实现 并注册（Spring
 * Bean 自动注册 或 {@link LogOutputStrategyProvider} SPI），配置时通过策略名选用。
 */
public interface LogOutputStrategy {

    /**
     * 策略名，用于日志配置中通过 &lt;strategy&gt; 选择，如 "file"。
     */
    default String name() {
        return getClass().getSimpleName();
    }

    /**
     * 初始化策略（打开文件流、建立连接等）。
     */
    void start(Context context);

    /**
     * 输出一条日志事件，由策略自行决定格式与目的地。
     */
    void output(ILoggingEvent event);

    /**
     * 释放策略占用的资源。
     */
    default void stop() {}

}
