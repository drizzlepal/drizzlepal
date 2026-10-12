package com.drizzlepal.domains.agentic.domain.exception;

import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 会话未找到异常。 */
public class SessionNotFoundException extends DomainException {

    public SessionNotFoundException(SessionId sessionId) {
        super("会话未找到: " + sessionId.getValue());
    }
}