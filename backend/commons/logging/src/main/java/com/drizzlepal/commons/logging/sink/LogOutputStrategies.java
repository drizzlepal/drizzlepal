package com.drizzlepal.commons.logging.sink;

import java.util.Map;
import java.util.ServiceLoader;
import java.util.concurrent.ConcurrentHashMap;

import ch.qos.logback.core.util.OptionHelper;

/**
 * 日志输出策略注册表：按策略名解析 {@link LogOutputStrategy}。
 *
 * <p>
 * 解析顺序：先查注册表（Spring 容器 Bean 由自动配置在容器就绪后批量注册，也可手动调用 {@link #register}），再回退到
 * {@link LogOutputStrategyProvider} SPI。
 */
public final class LogOutputStrategies {

    /** 日志输出策略注册表，按策略名缓存策略实例。 */
    private static final Map<String, LogOutputStrategy> REGISTRY = new ConcurrentHashMap<>();

    private LogOutputStrategies() {}

    /**
     * 注册策略，同名后注册的覆盖先注册的。
     */
    public static void register(LogOutputStrategy strategy) {
        if (strategy == null) {
            return;
        }
        REGISTRY.put(strategy.name(), strategy);
    }

    /**
     * 按策略名注销，返回是否命中。
     */
    public static boolean unregister(String name) {
        return name != null && REGISTRY.remove(name) != null;
    }

    /**
     * 按策略名解析策略，注册表未命中时回退到 SPI。
     */
    public static LogOutputStrategy find(String name) {
        if (OptionHelper.isNullOrEmpty(name)) {
            return null;
        }
        LogOutputStrategy strategy = REGISTRY.get(name);
        if (strategy != null) {
            return strategy;
        }
        return findByProvider(name);
    }

    private static LogOutputStrategy findByProvider(String name) {
        for (LogOutputStrategyProvider provider : ServiceLoader.load(LogOutputStrategyProvider.class)) {
            LogOutputStrategy strategy = provider.create(name);
            if (strategy != null) {
                return strategy;
            }
        }
        return null;
    }

}
