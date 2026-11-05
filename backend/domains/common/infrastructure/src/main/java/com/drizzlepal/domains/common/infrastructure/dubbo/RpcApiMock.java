package com.drizzlepal.domains.common.infrastructure.dubbo;

/**
 * Dubbo 消费端降级 Mock 的标记接口。
 *
 * <p>
 * 所有在 {@code infrastructure.dubbo.mock} 包下的 Mock 类必须实现此接口，由 Dubbo 反射
 * 创建（非 Spring Bean，无参构造，不注入依赖），仅在 RPC 层失败（超时/无提供者）时被调用。
 * archunit 规则强制：{@code infrastructure.dubbo.mock} 包下的类必须实现本接口且类名以
 * {@code Mock} 结尾。
 * </p>
 */
public interface RpcApiMock {

    /**
     * 标记接口，不声明任何方法。Mock 类直接实现 {@code RpcApi} 接口并在此标记即可。
     */

}
