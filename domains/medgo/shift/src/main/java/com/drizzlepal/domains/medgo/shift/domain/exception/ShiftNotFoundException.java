package com.drizzlepal.domains.medgo.shift.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 号源排班不存在异常。 */
public class ShiftNotFoundException extends DomainException {

    public ShiftNotFoundException(String shiftId) {
        super("号源排班不存在: " + shiftId);
    }

}