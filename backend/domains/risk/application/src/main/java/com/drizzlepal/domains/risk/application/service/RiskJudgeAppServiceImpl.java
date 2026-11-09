package com.drizzlepal.domains.risk.application.service;

import java.time.LocalDateTime;
import java.util.UUID;

import com.drizzlepal.domains.risk.domain.model.valueobject.RiskDecisionResultDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngineDomainService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风险判定服务基础设施实现：调用 RiskEngineDomainService 执行判定，并将结果持久化为风险事件。
 */
public class RiskJudgeAppServiceImpl implements RiskJudgeAppService, ApplicationService {

    /**
     * 风险引擎域服务
     */
    private final RiskEngineDomainService riskEngine;
    /**
     * 风险事件仓储
     */
    private final RiskEventRepositoryDomainRepository eventRepository;
    /**
     * Jackson 对象映射器
     */
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 构造风险判定服务实现。 */
    public RiskJudgeAppServiceImpl(RiskEngineDomainService riskEngine,
            RiskEventRepositoryDomainRepository eventRepository) {
        this.riskEngine = riskEngine;
        this.eventRepository = eventRepository;
    }

    @Override
    public RiskDecisionResultDomainValueObj judge(String scene, String userId, String identifier, String ip,
            String deviceId, String traceId, String extraParams) {
        RiskDecisionResultDomainValueObj result = riskEngine.judge(scene, userId, identifier, ip, deviceId,
                extraParams);

        // 持久化风险事件
        String id = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        String hitRuleCodesJson;
        try {
            hitRuleCodesJson = objectMapper.writeValueAsString(result.getHitRuleCodes());
        } catch (Exception e) {
            hitRuleCodesJson = "[]";
        }
        RiskEventDomainValueObj event = new RiskEventDomainValueObj(id, scene, traceId, userId, identifier, ip,
                deviceId, result.getScore(), result.getLevel().name(), result.getDecision().name(), hitRuleCodesJson,
                result.getMessage(), now, now, userId);
        eventRepository.save(event);

        return result;
    }

}
