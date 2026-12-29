package com.drizzlepal.domains.risk.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RiskCaptchaVerifyInfraRequestTest {

    @Test
    void constructor_shouldExposeAllFields() {
        RiskCaptchaVerifyInfraRequest request = new RiskCaptchaVerifyInfraRequest("captcha-1", "ABCD");

        TestIo.input("captchaId", request.getCaptchaId());

        assertEquals("captcha-1", request.getCaptchaId());
        assertEquals("ABCD", request.getCode());
    }

    @Test
    void defaultConstructor_shouldHaveNullDefaults() {
        TestIo.input("call", "defaultConstructor");
        RiskCaptchaVerifyInfraRequest request = new RiskCaptchaVerifyInfraRequest();
        TestIo.output("captchaId", request.getCaptchaId());

        assertNull(request.getCaptchaId());
        assertNull(request.getCode());
    }

}
