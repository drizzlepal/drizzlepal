package com.drizzlepal.domains.risk.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;

import static org.junit.jupiter.api.Assertions.*;

class RiskExceptionTestDomainException extends RiskDomainException {

    RiskExceptionTestDomainException() {
        super("test");
    }

    @Test
    void shouldDeriveErrorCodeFromRuleNotFoundException() {
        DomainException ex = new RiskRuleNotFoundAppExceptionDomainException("规则不存在");
        TestIo.input("message", "规则不存在");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("RiskRuleNotFoundApp", ex.getErrorCode());
        assertEquals("规则不存在", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromRuleDuplicateException() {
        DomainException ex = new RiskRuleDuplicateAppExceptionDomainException("规则编码重复");
        TestIo.input("message", "规则编码重复");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("RiskRuleDuplicateApp", ex.getErrorCode());
        assertEquals("规则编码重复", ex.getMessage());
    }

    @Test
    void shouldSupportMessageAndCauseConstructorsOfBaseClass() {
        RiskDomainException ex = new RiskDomainException("消息", new IllegalStateException("root")) {
        };
        TestIo.input("message", "消息");
        TestIo.output("causeMessage", ex.getCause().getMessage());
        assertEquals("消息", ex.getMessage());
        assertEquals("root", ex.getCause().getMessage());
    }

    @Test
    void shouldBeRuntimeException() {
        RiskDomainException ex = new RiskDomainException("msg") {
        };
        TestIo.input("message", "msg");
        TestIo.output("isRuntimeException", ex instanceof RuntimeException);
        assertInstanceOf(RuntimeException.class, ex);
    }

}
