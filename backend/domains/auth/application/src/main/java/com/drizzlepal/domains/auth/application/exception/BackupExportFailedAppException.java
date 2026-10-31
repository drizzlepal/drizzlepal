package com.drizzlepal.domains.auth.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 备份导出失败异常（生成 zip 或序列化清单失败），映射统一错误响应。 */
public class BackupExportFailedAppException extends ApplicationException {

    /**
     * 构造备份导出失败异常。
     *
     * @param message
     *        错误描述
     */
    public BackupExportFailedAppException(String message) {
        super(message);
    }

    /**
     * 构造备份导出失败异常（携带底层异常）。
     *
     * @param message
     *        错误描述
     * @param cause
     *        底层异常
     */
    public BackupExportFailedAppException(String message, Throwable cause) {
        super(message, cause);
    }

}
