package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 项目经历不存在异常。 */
public class ProjectExperienceNotFoundExceptionDomainException extends DomainException {

    public ProjectExperienceNotFoundExceptionDomainException(String projectId) {
        super("项目经历不存在: " + projectId);
    }

}
