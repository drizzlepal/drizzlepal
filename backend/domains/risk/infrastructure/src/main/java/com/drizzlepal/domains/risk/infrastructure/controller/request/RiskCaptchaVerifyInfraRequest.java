package com.drizzlepal.domains.risk.infrastructure.controller.request;
import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

/**
 * 验证码校验请求：captchaId 与用户输入的验证码。
 */
public  class RiskCaptchaVerifyInfraRequest implements InfrastructureRequest {

    private String captchaId;

    private String code;

    /** 无参构造。 */
    public RiskCaptchaVerifyInfraRequest () {}

    /** 全参构造。 */
    public RiskCaptchaVerifyInfraRequest (String captchaId, String code) {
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
