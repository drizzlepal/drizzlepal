package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 项目经历不存在异常。 */
public class ProjectExperienceNotFoundException extends DomainException {

    public ProjectExperienceNotFoundException(String projectId) {
        super("项目经历不存在: " + projectId);
    }

}
