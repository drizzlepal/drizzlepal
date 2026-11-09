package com.drizzlepal.domains.medgo.shift.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 号源排班不存在异常。 */
public class ShiftNotFoundExceptionDomainException extends DomainException {

    /** 构造号源排班不存在异常。 */
    public ShiftNotFoundExceptionDomainException(String shiftId) {
        super("号源排班不存在: " + shiftId);
    }

}