package com.drizzlepal.domains.risk.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/**
 * 验证码生成响应：captchaId 用于后续校验，imageBase64 为图片 Base64 编码。
 */
public class RiskCaptchaGenerateInfraResult implements InfrastructureResponse {

    /**
     * 验证码标识，用于后续校验。
     */
    private String captchaId;

    /**
     * 验证码图片 Base64 编码。
     */
    private String imageBase64;

    /** 无参构造。 */
    public RiskCaptchaGenerateInfraResult() {}

    /** 全参构造。 */
    public RiskCaptchaGenerateInfraResult(String captchaId, String imageBase64) {
        this.captchaId = captchaId;
        this.imageBase64 = imageBase64;
    }

    /** 获取验证码标识，用于后续校验。 */
    public String getCaptchaId() {
        return captchaId;
    }

    /** 获取验证码图片 Base64 编码。 */
    public String getImageBase64() {
        return imageBase64;
    }
}
