package com.drizzlepal.domains.medgo.registration.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 挂号单归属校验失败异常。 */
public class RegistrationOrderOwnershipExceptionDomainException extends DomainException {

    /** 构造挂号单归属校验失败异常。 */
    public RegistrationOrderOwnershipExceptionDomainException(String orderId) {
        super("无权访问该挂号单: " + orderId);
    }

}