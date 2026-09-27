package com.drizzlepal.domains.medgo.registration.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 挂号单不存在异常。 */
public class RegistrationOrderNotFoundException extends DomainException {

    public RegistrationOrderNotFoundException(String orderId) {
        super("挂号单不存在: " + orderId);
    }

}