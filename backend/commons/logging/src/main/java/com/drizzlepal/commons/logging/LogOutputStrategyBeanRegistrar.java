package com.drizzlepal.commons.logging;

import java.util.List;

import org.springframework.beans.factory.SmartInitializingSingleton;

import com.drizzlepal.commons.logging.sink.AsyncLogAppender;
import com.drizzlepal.commons.logging.sink.LogOutputStrategies;
import com.drizzlepal.commons.logging.sink.LogOutputStrategy;

/**
 * 容器就绪后，将 Spring 容器中所有 {@link LogOutputStrategy} Bean 注册到静态注册表， 供
 * {@link AsyncLogAppender} 在日志配置中按策略名选用。
 */
public class LogOutputStrategyBeanRegistrar implements SmartInitializingSingleton {

    /** 容器中所有的 LogOutputStrategy Bean 列表，用于批量注册。 */
    private final List<LogOutputStrategy> strategies;

    /**
     * 构造日志输出策略 Bean 注册器。
     *
     * @param strategies 容器中所有的 LogOutputStrategy Bean 列表
     */
    public LogOutputStrategyBeanRegistrar(List<LogOutputStrategy> strategies) {
        this.strategies = strategies;
    }

    @Override
    public void afterSingletonsInstantiated() {
        strategies.forEach(LogOutputStrategies::register);
    }

}
