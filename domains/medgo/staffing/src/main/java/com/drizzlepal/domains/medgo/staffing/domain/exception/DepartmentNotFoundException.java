package com.drizzlepal.domains.medgo.staffing.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 科室不存在异常。 */
public class DepartmentNotFoundException extends DomainException {

    public DepartmentNotFoundException(String departmentId) {
        super("科室不存在: " + departmentId);
    }

}