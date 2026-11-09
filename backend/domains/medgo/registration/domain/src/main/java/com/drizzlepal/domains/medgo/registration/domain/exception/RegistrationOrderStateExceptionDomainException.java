package com.drizzlepal.domains.medgo.registration.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 挂号单当前状态不允许该操作异常。 */
public class RegistrationOrderStateExceptionDomainException extends DomainException {

    /** 构造挂号单当前状态不允许该操作异常。 */
    public RegistrationOrderStateExceptionDomainException(String orderId, String expected, String actual) {
        super("挂号单状态不允许该操作，期望 " + expected + "，当前 " + actual + "：" + orderId);
    }

}