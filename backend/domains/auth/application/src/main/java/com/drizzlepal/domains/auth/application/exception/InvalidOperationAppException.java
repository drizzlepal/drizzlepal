package com.drizzlepal.domains.auth.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 非法操作异常（如吊销他人/当前会话、参数缺失等用例前置校验失败）。 */
public class InvalidOperationAppException extends ApplicationException {

    /**
     * 构造非法操作异常。
     *
     * @param message 可读原因
     */
    public InvalidOperationAppException(String message) {
        super(message);
    }

}
