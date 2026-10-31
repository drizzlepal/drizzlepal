package com.drizzlepal.domains.risk.application.service;

import com.drizzlepal.domains.risk.application.dto.RiskCaptchaGenerateAppDto;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 验证码服务基础设施实现（占位实现，后续接入 Kaptcha/Arcticus 等验证码库）。
 */
public class RiskCaptchaAppServiceImpl implements RiskCaptchaAppService, ApplicationService {

    @Override
    public RiskCaptchaGenerateAppDto generate(String scene, String target) {
        String captchaId = java.util.UUID.randomUUID().toString().replace("-", "");
        // 占位：实际应生成图片 Base64，此处返回空图，前端可据 captchaId 后续校验
        return new RiskCaptchaGenerateAppDto(captchaId, null);
    }

    @Override
    public boolean verify(String captchaId, String code) {
        // 占位：实际应校验验证码是否匹配，此处默认通过
        return true;
    }
}
