package com.drizzlepal.domains.risk.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 风控规则编码重复异常。 */
public class RiskRuleDuplicateException extends ApplicationException {

    public RiskRuleDuplicateException(String message) {
        super(message);
    }

}
