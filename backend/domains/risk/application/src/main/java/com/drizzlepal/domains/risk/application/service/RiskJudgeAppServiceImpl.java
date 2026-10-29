package com.drizzlepal.domains.risk.application.service;

import java.time.LocalDateTime;
import java.util.UUID;

import com.drizzlepal.domains.risk.domain.model.valueobject.RiskDecisionResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEvent;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngine;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风险判定服务基础设施实现：调用 RiskEngine 执行判定，并将结果持久化为风险事件。
 */
public class RiskJudgeAppServiceImpl implements RiskJudgeAppService, ApplicationService {

    private final RiskEngine riskEngine;
    private final RiskEventRepository eventRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RiskJudgeAppServiceImpl(RiskEngine riskEngine, RiskEventRepository eventRepository) {
        this.riskEngine = riskEngine;
        this.eventRepository = eventRepository;
    }

    @Override
    public RiskDecisionResult judge(String scene, String userId, String identifier, String ip, String deviceId,
            String traceId, String extraParams) {
        RiskDecisionResult result = riskEngine.judge(scene, userId, identifier, ip, deviceId, extraParams);

        // 持久化风险事件
        String id = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        String hitRuleCodesJson;
        try {
            hitRuleCodesJson = objectMapper.writeValueAsString(result.hitRuleCodes());
        } catch (Exception e) {
            hitRuleCodesJson = "[]";
        }
        RiskEvent event = new RiskEvent(id, scene, traceId, userId, identifier, ip, deviceId, result.score(),
                result.level().name(), result.decision().name(), hitRuleCodesJson, result.message(), now, now, userId);
        eventRepository.save(event);

        return result;
    }

}
