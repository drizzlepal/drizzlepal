package com.drizzlepal.domains.auth.infrastructure.exception;

import com.drizzlepal.domains.common.infrastructure.exception.InfrastructureException;

/** 备份对象存储访问异常（MinIO 上传/下载/预签名/删除失败），映射 500 统一错误响应。 */
public class BackupStorageException extends InfrastructureException {

    public BackupStorageException(String message, Throwable cause) {
        super(message, cause);
    }

}
