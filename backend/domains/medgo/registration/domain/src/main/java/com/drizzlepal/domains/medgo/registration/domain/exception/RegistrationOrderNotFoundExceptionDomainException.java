package com.drizzlepal.domains.medgo.registration.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 挂号单不存在异常。 */
public class RegistrationOrderNotFoundExceptionDomainException extends DomainException {

    /** 构造挂号单不存在异常。 */
    public RegistrationOrderNotFoundExceptionDomainException(String orderId) {
        super("挂号单不存在: " + orderId);
    }

}