package com.drizzlepal.domains.risk.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

/**
 * 验证码校验请求：captchaId 与用户输入的验证码。
 */
public class RiskCaptchaVerifyInfraRequest implements InfrastructureRequest {

    /**
     * 验证码标识，用于关联生成的验证码。
     */
    private String captchaId;

    /**
     * 用户输入的验证码内容。
     */
    private String code;

    /** 无参构造。 */
    public RiskCaptchaVerifyInfraRequest() {}

    /** 全参构造。 */
    public RiskCaptchaVerifyInfraRequest(String captchaId, String code) {
        this.captchaId = captchaId;
        this.code = code;
    }

    /** 获取验证码标识，用于关联生成的验证码。 */
    public String getCaptchaId() {
        return captchaId;
    }

    /** 获取用户输入的验证码内容。 */
    public String getCode() {
        return code;
    }
}
