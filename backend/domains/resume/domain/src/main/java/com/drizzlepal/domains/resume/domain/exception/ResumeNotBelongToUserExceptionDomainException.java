package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 简历不属于当前用户异常。 */
public class ResumeNotBelongToUserExceptionDomainException extends DomainException {

    /**
     * 构造简历不属于当前用户异常。
     *
     * @param resumeId 简历 ID
     */
    public ResumeNotBelongToUserExceptionDomainException(String resumeId) {
        super("简历不属于当前用户: " + resumeId);
    }

}
