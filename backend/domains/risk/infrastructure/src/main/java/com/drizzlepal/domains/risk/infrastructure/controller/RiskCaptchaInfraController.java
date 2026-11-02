package com.drizzlepal.domains.risk.infrastructure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.risk.infrastructure.controller.request.RiskCaptchaVerifyInfraRequest;
import com.drizzlepal.domains.risk.infrastructure.controller.response.RiskCaptchaGenerateInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 验证码控制器：生成图形验证码与校验验证码，供风控 CHALLENGE 决策使用。
 */
@Tag(name = "风控验证码")
@RestController
@RequestMapping("/api/risk/captcha")
public class RiskCaptchaInfraController implements InfrastructureController {

    /** 生成图形验证码。 */
    @Operation(summary = "生成图形验证码")
    @AuditLog(module = "risk-captcha", action = "generateCaptcha", targetType = "captcha")
    @GetMapping("/image")
    public ResponseEntity<RiskCaptchaGenerateInfraResult> generateCaptcha(@RequestParam String scene,
            @RequestParam String target) {
        LogUtils.interfaceLog("接口调用 GET /api/risk/captcha/image scene={} target={}", scene, target);
        // TODO: 接入验证码生成服务（Kaptcha/Arcticus 等），此处返回占位
        String captchaId = java.util.UUID.randomUUID().toString().replace("-", "");
        RiskCaptchaGenerateInfraResult response = new RiskCaptchaGenerateInfraResult(captchaId, null);
        return ResponseEntity.ok(response);
    }

    /** 校验图形验证码。 */
    @Operation(summary = "校验图形验证码")
    @AuditLog(module = "risk-captcha", action = "verify", targetType = "captcha")
    @PostMapping("/verify")
    public ResponseEntity<Boolean> verifyCaptcha(@RequestBody RiskCaptchaVerifyInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/risk/captcha/verify captchaId={}", request.getCaptchaId());
        // TODO: 接入验证码校验服务，此处返回占位
        return ResponseEntity.ok(true);
    }
}
