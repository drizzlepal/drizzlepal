package com.drizzlepal.domains.auth.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 备份归档非法异常（zip 路径穿越、缺少或非法 manifest.json、压缩包不可读），映射 400 错误响应。 */
public class BackupArchiveInvalidException extends ApplicationException {

    /**
     * 构造备份归档非法异常。
     *
     * @param message
     *        错误描述
     */
    public BackupArchiveInvalidException(String message) {
        super(message);
    }

}
