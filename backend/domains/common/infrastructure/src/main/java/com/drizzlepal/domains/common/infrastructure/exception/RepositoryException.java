package com.drizzlepal.domains.common.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/**
 * 仓储数据访问异常：基础设施层将数据库、驱动、连接等技术异常收敛后的统一异常类型。
 *
 * <p>
 * 该异常不携带任何厂商特定的 SQL 细节，仅向上层暴露业务可读的上下文与 {@link #getErrorCode()}，
 * 确保技术异常不会泄漏到领域层与应用层。
 * </p>
 */
public class RepositoryException extends RuntimeException implements InfrastructureException {

    /** 构造仓储数据访问异常。 */
    public RepositoryException(String message) {
        super(message);
    }

    /** 构造仓储数据访问异常。 */
    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
