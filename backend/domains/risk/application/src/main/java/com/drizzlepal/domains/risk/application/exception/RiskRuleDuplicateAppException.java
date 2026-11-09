package com.drizzlepal.domains.risk.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 风控规则编码重复异常。 */
public class RiskRuleDuplicateAppException extends ApplicationException {

    /** 构造风控规则编码重复异常。 */
    public RiskRuleDuplicateAppException(String message) {
        super(message);
    }

}
