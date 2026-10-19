package com.drizzlepal.domains.medgo.registration.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 挂号单归属校验失败异常。 */
public class RegistrationOrderOwnershipException extends DomainException {

    public RegistrationOrderOwnershipException(String orderId) {
        super("无权访问该挂号单: " + orderId);
    }

}