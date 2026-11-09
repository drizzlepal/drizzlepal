package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 知识条目不存在异常。 */
public class KnowledgeEntryNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造知识条目不存在异常。
     *
     * @param knowledgeId 知识条目 ID
     */
    public KnowledgeEntryNotFoundExceptionDomainException(String knowledgeId) {
        super("知识条目不存在: " + knowledgeId);
    }

}
