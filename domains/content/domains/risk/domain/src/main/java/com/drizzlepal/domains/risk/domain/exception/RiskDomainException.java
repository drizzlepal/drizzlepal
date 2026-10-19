package com.drizzlepal.domains.risk.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 风控域领域异常基类。 */
public abstract class RiskDomainException extends DomainException {

    protected RiskDomainException(String message) {
        super(message);
    }

    protected RiskDomainException(String message, Throwable cause) {
        super(message, cause);
    }

}
