package com.drizzlepal.domains.risk.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 验证码生成响应：captchaId 用于后续校验，imageBase64 为图片 Base64 编码。
 */
public record RiskCaptchaGenerateAppDto(String captchaId, String imageBase64) implements ApplicationDto { }
