package com.drizzlepal.domains.medgo.staffing.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 科室名称已存在异常。 */
public class DepartmentNameExistsException extends ApplicationException {

    public DepartmentNameExistsException(String name) {
        super("科室名称已存在: " + name);
    }

}