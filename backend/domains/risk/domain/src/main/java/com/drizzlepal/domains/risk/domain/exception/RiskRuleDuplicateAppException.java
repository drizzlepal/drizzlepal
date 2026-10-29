package com.drizzlepal.domains.risk.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 风控规则编码重复异常。 */
public class RiskRuleDuplicateAppException extends DomainException {

    public RiskRuleDuplicateAppException(String message) {
        super(message);
    }

}
