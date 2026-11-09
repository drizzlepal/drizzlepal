package com.drizzlepal.domains.risk.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 风控规则不存在异常。 */
public class RiskRuleNotFoundAppException extends ApplicationException {

    /** 构造风控规则不存在异常。 */
    public RiskRuleNotFoundAppException(String message) {
        super(message);
    }

}
