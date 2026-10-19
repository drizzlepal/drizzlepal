package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 设置项未找到异常。 */
public class SettingNotFoundException extends DomainException {

    public SettingNotFoundException(String key) {
        super("设置项未找到: " + key);
    }

    public SettingNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

}
