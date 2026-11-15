package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 个人资料不合法异常（昵称/简介/头像 URL 超长或格式非法）。 */
public class InvalidProfileExceptionDomainException extends DomainException {

    /**
     * 构造个人资料不合法异常。
     *
     * @param message 可读原因
     */
    public InvalidProfileExceptionDomainException(String message) {
        super(message);
    }

}
