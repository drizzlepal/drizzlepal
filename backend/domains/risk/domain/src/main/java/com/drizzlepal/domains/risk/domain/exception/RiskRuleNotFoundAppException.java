package com.drizzlepal.domains.risk.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 风控规则不存在异常。 */
public class RiskRuleNotFoundAppException extends DomainException {

    public RiskRuleNotFoundAppException(String message) {
        super(message);
    }

}
