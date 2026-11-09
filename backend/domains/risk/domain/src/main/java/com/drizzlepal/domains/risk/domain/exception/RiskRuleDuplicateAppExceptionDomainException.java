package com.drizzlepal.domains.risk.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 风控规则编码重复异常。 */
public class RiskRuleDuplicateAppExceptionDomainException extends DomainException {

    /** 构造风控规则编码重复异常。 */
    public RiskRuleDuplicateAppExceptionDomainException(String message) {
        super(message);
    }

}
