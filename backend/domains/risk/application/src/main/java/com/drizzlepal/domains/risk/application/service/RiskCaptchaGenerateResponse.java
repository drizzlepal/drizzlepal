package com.drizzlepal.domains.risk.application.service;

/**
 * 验证码生成响应：captchaId 用于后续校验，imageBase64 为图片 Base64 编码。
 */
public record RiskCaptchaGenerateResponse(String captchaId, String imageBase64) {}
