package com.drizzlepal.domains.common.domain.exception;

/**
 * 基础设施层异常契约。
 *
 * <p>
 * 数据库、Redis、远程调用等技术性故障抛出该异常及其子类。{@link #getErrorCode()} 由具体子类 简单类名派生，例如
 * {@code RedisAccessException} 派生为 {@code RedisAccess}， 供 MVC 全局异常处理统一映射为 HTTP
 * 响应。
 * </p>
 */
public interface InfrastructureException extends InfrastructureExceptionContract {

    @Override
    default String getErrorCode() {
        return getClass().getSimpleName().replaceFirst("Exception$", "");
    }
}
