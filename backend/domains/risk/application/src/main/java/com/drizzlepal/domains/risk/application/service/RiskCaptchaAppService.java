package com.drizzlepal.domains.risk.application.service;

import com.drizzlepal.domains.risk.application.dto.RiskCaptchaGenerateAppDto;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 验证码服务：生成图形验证码与校验验证码，供风控 CHALLENGE 决策使用。
 */
public interface RiskCaptchaAppService extends ApplicationService {

    /**
     * 生成图形验证码。
     *
     * @param scene
     *        业务场景
     * @param target
     *        目标标识（用户ID/IP/设备ID）
     * @return 验证码 ID 与 Base64 编码的图片
     */
    RiskCaptchaGenerateAppDto generate(String scene, String target);

    /**
     * 校验验证码。
     *
     * @param captchaId
     *        验证码 ID
     * @param code
     *        用户输入的验证码
     * @return 校验是否通过
     */
    boolean verify(String captchaId, String code);
}
