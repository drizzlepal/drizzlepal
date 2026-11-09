package com.drizzlepal.domains.auth.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/** 备份对象存储访问异常（MinIO 上传/下载/预签名/删除失败），映射 500 统一错误响应。 */
public class BackupStorageInfraException extends RuntimeException implements InfrastructureException {

    /** 构造备份对象存储访问异常（MinIO 上传/下载/预签名/删除失败），映射 500 统一错误响应。 */
    public BackupStorageInfraException(String message, Throwable cause) {
        super(message, cause);
    }

}
