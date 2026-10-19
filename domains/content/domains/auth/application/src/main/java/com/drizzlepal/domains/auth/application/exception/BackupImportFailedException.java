package com.drizzlepal.domains.auth.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/**
 * 备份导入执行失败异常：导入脚本语句执行失败时抛出（已整体回滚），
 * 错误信息含出错的脚本文件与语句序号，映射 400 错误响应。
 */
public class BackupImportFailedException extends ApplicationException {

    /**
     * 构造备份导入执行失败异常。
     *
     * @param message
     *        错误描述（含出错文件与语句序号）
     * @param cause
     *        底层 SQL 执行异常
     */
    public BackupImportFailedException(String message, Throwable cause) {
        super(message, cause);
    }

}
