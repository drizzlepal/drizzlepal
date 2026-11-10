package com.drizzlepal.commons.logging.sink;

import java.util.List;

/**
 * 自定义日志输出策略的 SPI 工厂，经 {@link java.util.ServiceLoader} 发现。
 *
 * <p>
 * 各实现模块在 META-INF/services 注册本接口，按策略名返回实例；不负责该策略时返回 null。
 */
@FunctionalInterface
public interface LogOutputStrategyProvider {

    /**
     * 按策略名创建策略实例，不负责该名字时返回 null。
     */
    List<LogOutputStrategy> create(String name);

}
