package com.drizzlepal.domains.medgo.staffing.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 科室不存在异常。 */
public class DepartmentNotFoundExceptionDomainException extends DomainException {

    /** 构造科室不存在异常。 */
    public DepartmentNotFoundExceptionDomainException(String departmentId) {
        super("科室不存在: " + departmentId);
    }

}