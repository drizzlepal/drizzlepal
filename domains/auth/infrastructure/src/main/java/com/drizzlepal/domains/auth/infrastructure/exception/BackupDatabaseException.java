package com.drizzlepal.domains.auth.infrastructure.exception;

import com.drizzlepal.domains.common.infrastructure.exception.InfrastructureException;

/** 备份数据库访问异常（枚举表/读取行等 JDBC 技术故障，不含导入语句执行失败），映射 500 统一错误响应。 */
public class BackupDatabaseException extends InfrastructureException {

    public BackupDatabaseException(String message, Throwable cause) {
        super(message, cause);
    }

}
