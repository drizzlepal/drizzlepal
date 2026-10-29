package com.drizzlepal.domains.risk.application.service;

/**
 * 验证码校验请求：captchaId 与用户输入的验证码。
 */
public record RiskCaptchaVerifyRequest(String captchaId, String code) {}
