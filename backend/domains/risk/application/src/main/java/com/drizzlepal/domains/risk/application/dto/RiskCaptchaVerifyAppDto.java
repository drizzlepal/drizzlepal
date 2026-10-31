package com.drizzlepal.domains.risk.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 验证码校验请求：captchaId 与用户输入的验证码。
 */
public record RiskCaptchaVerifyAppDto(String captchaId, String code) implements ApplicationDto { }
