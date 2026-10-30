package com.drizzlepal.domains.medgo.shared.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 医生不存在异常。 */
public class DoctorNotFoundDomainException extends DomainException {

    public DoctorNotFoundDomainException(String doctorId) {
        super("医生不存在: " + doctorId);
    }

}