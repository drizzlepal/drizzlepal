package com.drizzlepal.domains.auth.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/** 备份业务对象存储访问异常（MinIO 枚举/读取/回放业务对象失败），映射 500 统一错误响应。 */
public class BackupObjectStorageInfraException extends RuntimeException implements InfrastructureException {

    /** 构造备份业务对象存储访问异常（MinIO 枚举/读取/回放业务对象失败），映射 500 统一错误响应。 */
    public BackupObjectStorageInfraException(String message, Throwable cause) {
        super(message, cause);
    }

}
