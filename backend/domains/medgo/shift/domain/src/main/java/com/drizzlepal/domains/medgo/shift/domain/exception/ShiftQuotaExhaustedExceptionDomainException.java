package com.drizzlepal.domains.medgo.shift.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 号源已约满异常。 */
public class ShiftQuotaExhaustedExceptionDomainException extends DomainException {

    /** 构造号源已约满异常。 */
    public ShiftQuotaExhaustedExceptionDomainException(String shiftId) {
        super("号源已约满: " + shiftId);
    }

}