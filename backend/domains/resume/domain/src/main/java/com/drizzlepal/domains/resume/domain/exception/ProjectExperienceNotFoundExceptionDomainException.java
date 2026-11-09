package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 项目经历不存在异常。 */
public class ProjectExperienceNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造项目经历不存在异常。
     *
     * @param projectId 项目经历 ID
     */
    public ProjectExperienceNotFoundExceptionDomainException(String projectId) {
        super("项目经历不存在: " + projectId);
    }

}
