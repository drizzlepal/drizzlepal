package com.drizzlepal.domains.risk.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 验证码生成响应：captchaId 用于后续校验，imageBase64 为图片 Base64 编码。
 */
@AllArgsConstructor
@Data
public class RiskCaptchaGenerateAppDto implements ApplicationDto {

    /**
     * 验证码 ID，用于后续验证码校验关联
     */
    String captchaId;

    /**
     * 验证码图片 Base64 编码
     */
    String imageBase64;

}
