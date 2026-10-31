package com.drizzlepal.domains.audit.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.audit.application.dto.AuditIngestAppDto;

/**
 * 运行日志采集挂载器：应用就绪后把 {@link RuntimeLogCollectorAppenderInfraConfig} 程序化挂到 root
 * logger（不动任何 logback-spring.xml），停止时摘除，避免重复或跨应用残留。
 */
public class RuntimeLogCollectorMountInfraConfig implements SmartLifecycle, InfrastructureConfig {

    private final AuditIngestAppDto buffer;

    private final String serviceName;

    private final List<AppenderHandleInfraConfig> attached = new ArrayList<>();

    private boolean running;

    /**
     * 构造采集挂载器。
     *
     * @param buffer
     *        采集有界缓冲
     * @param serviceName
     *        当前服务标识
     */
    public RuntimeLogCollectorMountInfraConfig(AuditIngestAppDto buffer, String serviceName) {
        this.buffer = buffer;
        this.serviceName = serviceName;
    }

    @Override
    public void start() {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        RuntimeLogCollectorAppenderInfraConfig appender = new RuntimeLogCollectorAppenderInfraConfig(buffer,
                serviceName);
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
    private record AppenderHandleInfraConfig(Logger logger,
            RuntimeLogCollectorAppenderInfraConfig appender) implements InfrastructureConfig {}
}
