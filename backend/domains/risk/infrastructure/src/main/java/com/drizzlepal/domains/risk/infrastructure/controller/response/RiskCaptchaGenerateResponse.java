package com.drizzlepal.domains.risk.infrastructure.controller.response;

/**
 * 验证码生成响应：captchaId 用于后续校验，imageBase64 为图片 Base64 编码。
 */
public class RiskCaptchaGenerateResponse {

    private String captchaId;

    private String imageBase64;

    /** 无参构造。 */
    public RiskCaptchaGenerateResponse() {}

    /** 全参构造。 */
    public RiskCaptchaGenerateResponse(String captchaId, String imageBase64) {
        this.captchaId = captchaId;
        this.imageBase64 = imageBase64;
    }

    public String getCaptchaId() {
        return captchaId;
    }

    public String getImageBase64() {
        return imageBase64;
    }
}
