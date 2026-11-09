package com.drizzlepal.commons.logging;

import com.drizzlepal.commons.logging.sink.RuntimeLogCollectorAppender;

import ch.qos.logback.classic.Logger;

/**
 * 运行时日志收集器配置
 */
public class AppenderHandleInfraConfig {

    /**
     * 日志记录器
     */
    private Logger logger;

    /**
     * 日志记录器附加器
     */
    private RuntimeLogCollectorAppender appender;

    /**
     * 构造函数
     * 
     * @param logger   日志记录器
     * @param appender 日志记录器附加器
     */
    public AppenderHandleInfraConfig(Logger logger, RuntimeLogCollectorAppender appender) {
        this.logger = logger;
        this.appender = appender;
    }

    /**
     * 获取日志记录器
     * 
     * @return 日志记录器
     */
    public Logger getLogger() {
        return logger;
    }

    /**
     * 设置日志记录器
     * 
     * @param logger 日志记录器
     */
    public void setLogger(Logger logger) {
        this.logger = logger;
    }

    /**
     * 获取日志记录器附加器
     * 
     * @return 日志记录器附加器
     */
    public RuntimeLogCollectorAppender getAppender() {
        return appender;
    }

    /**
     * 设置日志记录器附加器
     * 
     * @param appender 日志记录器附加器
     */
    public void setAppender(RuntimeLogCollectorAppender appender) {
        this.appender = appender;
    }

}
