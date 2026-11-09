package com.drizzlepal.domains.common.domain.exception;

/**
 * 领域异常契约。
 */
public interface DomainExceptionContract {

    /**
     * 获取错误码。
     *
     * @return 错误码
     */
    String getErrorCode();
}
