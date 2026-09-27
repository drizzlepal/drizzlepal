package com.drizzlepal.domains.medgo.staffing.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 医生不存在异常。 */
public class DoctorNotFoundException extends DomainException {

    public DoctorNotFoundException(String doctorId) {
        super("医生不存在: " + doctorId);
    }

}