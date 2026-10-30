package com.drizzlepal.domains.medgo.shift.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 排班已停诊异常。 */
public class ShiftClosedExceptionDomainException extends DomainException {

    public ShiftClosedExceptionDomainException(String shiftId) {
        super("排班已停诊，不可预约: " + shiftId);
    }

}