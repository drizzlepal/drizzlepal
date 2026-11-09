package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 设置项未找到异常。 */
public class SettingNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造设置项未找到异常。
     *
     * @param key 设置项键
     */
    public SettingNotFoundExceptionDomainException(String key) {
        super("设置项未找到: " + key);
    }

    /**
     * 构造设置项未找到异常。
     *
     * @param message 异常消息
     * @param cause   根因异常
     */
    public SettingNotFoundExceptionDomainException(String message, Throwable cause) {
        super(message, cause);
    }

}
