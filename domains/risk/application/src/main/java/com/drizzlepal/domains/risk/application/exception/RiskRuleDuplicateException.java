package com.drizzlepal.domains.risk.application.exception;

/** 风控规则编码重复异常。 */
public class RiskRuleDuplicateException extends RuntimeException {

    public RiskRuleDuplicateException(String message) {
        super(message);
    }
}
