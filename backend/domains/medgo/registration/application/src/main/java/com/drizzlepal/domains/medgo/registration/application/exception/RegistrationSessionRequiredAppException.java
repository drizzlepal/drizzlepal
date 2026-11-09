package com.drizzlepal.domains.medgo.registration.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 会话标识缺失异常。 */
public class RegistrationSessionRequiredAppException extends ApplicationException {

    /** 构造会话标识缺失异常。 */
    public RegistrationSessionRequiredAppException() {
        super("缺少会话标识（X-Session-Id）");
    }

}