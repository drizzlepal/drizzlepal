package com.drizzlepal.domains.risk.application.service;

import com.drizzlepal.domains.risk.domain.model.valueobject.RiskDecisionResultDomainValueObj;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风险判定服务：业务域在关键操作点调用，由风控引擎执行判定并返回结果。
 */
public interface RiskJudgeAppService extends ApplicationService {

    /**
     * 执行一次风险判定。
     *
     * @param scene
     *        业务场景（LOGIN/REGISTER/TRANSFER/WITHDRAW等）
     * @param userId
     *        用户编码
     * @param identifier
     *        登录标识/手机号
     * @param ip
     *        客户端IP
     * @param deviceId
     *        前端设备指纹
     * @param traceId
     *        链路追踪标识
     * @param extraParams
     *        扩展参数JSON
     * @return 判定结果
     */
    RiskDecisionResultDomainValueObj judge(String scene, String userId, String identifier, String ip, String deviceId,
            String traceId, String extraParams);
}
