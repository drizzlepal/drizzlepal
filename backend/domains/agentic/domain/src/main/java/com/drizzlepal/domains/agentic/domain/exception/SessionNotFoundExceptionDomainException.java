package com.drizzlepal.domains.agentic.domain.exception;

import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 会话未找到异常。 */
public class SessionNotFoundExceptionDomainException extends DomainException {

    /** 构造会话未找到异常。 */
    public SessionNotFoundExceptionDomainException(SessionIdDomainValueObj sessionId) {
        super("会话未找到: " + sessionId.getValue());
    }
}