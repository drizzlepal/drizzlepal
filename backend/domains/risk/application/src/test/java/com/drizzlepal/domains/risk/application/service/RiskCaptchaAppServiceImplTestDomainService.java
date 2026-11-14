package com.drizzlepal.domains.risk.application.service;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.application.dto.RiskCaptchaGenerateAppDto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 验证码服务单测：占位生成与校验。 */
class RiskCaptchaAppServiceImplTestDomainService implements com.drizzlepal.domains.common.domain.service.DomainService {

    private final RiskCaptchaAppService service = new RiskCaptchaAppServiceImpl();

    @Test
    void generate_shouldReturnCaptchaId() {
        TestIo.input("scene", "LOGIN");
        TestIo.input("target", "user-1");
        RiskCaptchaGenerateAppDto result = service.generate("LOGIN", "user-1");
        TestIo.output("captchaId", result.getCaptchaId());

        assertNotNull(result.getCaptchaId());
        assertFalse(result.getCaptchaId().isEmpty());
    }

    @Test
    void verify_shouldAlwaysReturnTrue() {
        TestIo.input("captchaId", "any-captcha-id");
        TestIo.input("code", "1234");
        TestIo.output("result", true);

        assertTrue(service.verify("any-captcha-id", "1234"));
    }

}
