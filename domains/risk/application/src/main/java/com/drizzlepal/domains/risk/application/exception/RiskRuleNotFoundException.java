package com.drizzlepal.domains.risk.application.exception;

/** 风控规则不存在异常。 */
public class RiskRuleNotFoundException extends RuntimeException {

    public RiskRuleNotFoundException(String message) {
        super(message);
    }
}
