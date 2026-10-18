package com.drizzlepal.domains.risk.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 风控规则不存在异常。 */
public class RiskRuleNotFoundException extends ApplicationException {

    public RiskRuleNotFoundException(String message) {
        super(message);
    }

}
