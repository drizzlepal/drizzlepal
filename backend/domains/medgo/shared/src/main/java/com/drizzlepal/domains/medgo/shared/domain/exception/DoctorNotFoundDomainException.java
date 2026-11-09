package com.drizzlepal.domains.medgo.shared.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 医生不存在异常。 */
public class DoctorNotFoundDomainException extends DomainException {

    /**
     * 构造医生不存在异常。
     *
     * @param doctorId 医生 ID
     */
    public DoctorNotFoundDomainException(String doctorId) {
        super("医生不存在: " + doctorId);
    }

}