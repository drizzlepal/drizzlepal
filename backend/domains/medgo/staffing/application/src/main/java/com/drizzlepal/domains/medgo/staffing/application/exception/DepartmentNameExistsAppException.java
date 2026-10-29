package com.drizzlepal.domains.medgo.staffing.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 科室名称已存在异常。 */
public class DepartmentNameExistsAppException extends ApplicationException {

    public DepartmentNameExistsAppException(String name) {
        super("科室名称已存在: " + name);
    }

}