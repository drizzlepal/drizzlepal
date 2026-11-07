package com.drizzlepal.commons.logging;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import com.drizzlepal.commons.logging.sink.RuntimeLogCollectorAppender;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;

/**
 * 运行日志采集挂载器：应用就绪后把 {@link RuntimeLogCollectorAppender} 程序化挂到 root logger（不动任何
 * logback-spring.xml），停止时摘除，避免重复或跨应用残留。
 */
public class RuntimeLogCollectorMountInfraConfig implements SmartLifecycle {

    /** 运行日志有界缓冲，用于批量落库。 */
    private final RuntimeLogBuffer buffer;

    /** 当前服务标识。 */
    private final String serviceName;

    /** 已挂载的 Appender 记录（logger + appender 配对），便于 stop 时逐一摘除。 */
    private final List<AppenderHandleInfraConfig> attached = new ArrayList<>();

    /** 挂载器是否运行中。 */
    private boolean running;

    /**
     * 构造采集挂载器。
     *
     * @param buffer      采集有界缓冲
     * @param serviceName 当前服务标识
     */
    public RuntimeLogCollectorMountInfraConfig(RuntimeLogBuffer buffer, String serviceName) {
        this.buffer = buffer;
        this.serviceName = serviceName;
    }

    @Override
    public void start() {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        RuntimeLogCollectorAppender appender = new RuntimeLogCollectorAppender(buffer, serviceName);
        appender.setName("AUDIT_RUNTIME_COLLECTOR");
        appender.setContext(context);
        appender.start();
        Logger rootLogger = context.getLogger(Logger.ROOT_LOGGER_NAME);
        rootLogger.addAppender(appender);
        attached.add(new AppenderHandleInfraConfig(rootLogger, appender));
        running = true;
        LogUtils.info("运行日志采集 Appender 已挂载 service={}", serviceName);
    }

    @Override
    public void stop() {
        for (AppenderHandleInfraConfig handle : attached) {
            handle.logger().detachAppender(handle.appender());
            handle.appender().stop();
        }
        attached.clear();
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    /** 挂载记录（logger + appender 配对，便于 stop 时逐一摘除）。 */
    private record AppenderHandleInfraConfig(Logger logger, RuntimeLogCollectorAppender appender) {}
}
