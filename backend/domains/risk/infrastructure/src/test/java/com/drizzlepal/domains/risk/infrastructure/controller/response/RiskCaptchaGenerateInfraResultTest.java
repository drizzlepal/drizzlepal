package com.drizzlepal.domains.risk.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RiskCaptchaGenerateInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        RiskCaptchaGenerateInfraResult result = new RiskCaptchaGenerateInfraResult("captcha-1", "base64image");

        TestIo.input("captchaId", result.getCaptchaId());

        assertEquals("captcha-1", result.getCaptchaId());
        assertEquals("base64image", result.getImageBase64());
    }

    @Test
    void defaultConstructor_shouldHaveNullDefaults() {
        TestIo.input("call", "defaultConstructor");
        RiskCaptchaGenerateInfraResult result = new RiskCaptchaGenerateInfraResult();
        TestIo.output("captchaId", result.getCaptchaId());

        assertNull(result.getCaptchaId());
        assertNull(result.getImageBase64());
    }

}
