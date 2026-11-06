package com.drizzlepal.domains.risk.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.Data;

/**
 * 验证码校验请求：captchaId 与用户输入的验证码。
 */
@Data
public class RiskCaptchaVerifyAppDto implements ApplicationDto {

    /**
     * 验证码 ID，关联生成的验证码
     */
    String captchaId;

    /**
     * 用户输入的验证码
     */
    String code;

}
