package com.drizzlepal.domains.risk.infrastructure.controller.request;

/**
 * 验证码校验请求：captchaId 与用户输入的验证码。
 */
public class RiskCaptchaVerifyRequest {

    private String captchaId;

    private String code;

    /** 无参构造。 */
    public RiskCaptchaVerifyRequest() {}

    /** 全参构造。 */
    public RiskCaptchaVerifyRequest(String captchaId, String code) {
        this.captchaId = captchaId;
        this.code = code;
    }

    public String getCaptchaId() {
        return captchaId;
    }

    public String getCode() {
        return code;
    }
}
