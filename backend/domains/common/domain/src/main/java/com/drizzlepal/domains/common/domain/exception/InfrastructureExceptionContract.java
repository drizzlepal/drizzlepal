package com.drizzlepal.domains.common.domain.exception;

/**
 * 基础设施异常契约。
 */
public interface InfrastructureExceptionContract {

    /**
     * 获取错误码。
     *
     * @return 错误码
     */
    String getErrorCode();
}
