package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 知识条目不存在异常。 */
public class KnowledgeEntryNotFoundExceptionDomainException extends DomainException {

    public KnowledgeEntryNotFoundExceptionDomainException(String knowledgeId) {
        super("知识条目不存在: " + knowledgeId);
    }

}
