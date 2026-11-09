package com.drizzlepal.domains.auth.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/** 备份数据库访问异常（枚举表/读取行等 JDBC 技术故障，不含导入语句执行失败），映射 500 统一错误响应。 */
public class BackupDatabaseInfraException extends RuntimeException implements InfrastructureException {

    /** 构造备份数据库访问异常（枚举表/读取行等 JDBC 技术故障，不含导入语句执行失败），映射 500 统一错误响应。 */
    public BackupDatabaseInfraException(String message, Throwable cause) {
        super(message, cause);
    }

}
