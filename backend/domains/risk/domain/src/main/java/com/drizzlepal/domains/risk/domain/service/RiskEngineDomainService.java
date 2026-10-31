package com.drizzlepal.domains.risk.domain.service;

import com.drizzlepal.domains.common.domain.service.DomainService;

import com.drizzlepal.domains.risk.domain.model.enums.RiskLevelDomainEnum;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskDecisionResultDomainValueObj;

/**
 * 风险判定引擎接口：风险场景判定与风险等级评估。
 */
public interface RiskEngineDomainService extends DomainService {

    /**
     * 对指定场景进行风险判定。
     *
     * @param scene
     *        业务场景，如 LOGIN/REGISTER/TRANSFER/WITHDRAW
     * @param userId
     *        用户 ID
     * @param identifier
     *        登录标识（手机号/邮箱/用户名）
     * @param ip
     *        客户端 IP
     * @param deviceId
     *        设备指纹/设备 ID
     * @param extraParams
     *        额外参数 JSON
     * @return 判定结果（决策/等级/分数/命中规则/原因）
     */
    RiskDecisionResultDomainValueObj judge(String scene, String userId, String identifier, String ip, String deviceId,
            String extraParams);

    /**
     * 根据分数评估风险等级。
     *
     * @param score
     *        风险分
     * @return 风险等级
     */
    RiskLevelDomainEnum levelOf(int score);
}
