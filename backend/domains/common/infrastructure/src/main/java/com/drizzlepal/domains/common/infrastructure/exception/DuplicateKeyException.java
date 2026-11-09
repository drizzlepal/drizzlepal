package com.drizzlepal.domains.common.infrastructure.exception;

/**
 * 唯一约束冲突异常：由 {@link DataSourceExceptionTranslator} 将各厂商重复键错误归一化后抛出。
 *
 * <p>
 * 不同数据源的错误码各异（PostgreSQL 23505、MySQL 1062/23000、Oracle ORA-00001、SQL Server
 * 2601/2627），统一收敛为该异常后，上层只需识别 {@link #getErrorCode()} 为 {@code DuplicateKey}。
 * </p>
 */
public class DuplicateKeyException extends RepositoryException {

    /** 构造唯一约束冲突异常。 */
    public DuplicateKeyException(String message) {
        super(message);
    }

    /** 构造唯一约束冲突异常。 */
    public DuplicateKeyException(String message, Throwable cause) {
        super(message, cause);
    }
}
