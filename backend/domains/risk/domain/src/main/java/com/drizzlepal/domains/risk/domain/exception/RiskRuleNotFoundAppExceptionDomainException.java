package com.drizzlepal.domains.risk.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 风控规则不存在异常。 */
public class RiskRuleNotFoundAppExceptionDomainException extends DomainException {

    /** 构造风控规则不存在异常。 */
    public RiskRuleNotFoundAppExceptionDomainException(String message) {
        super(message);
    }

}
