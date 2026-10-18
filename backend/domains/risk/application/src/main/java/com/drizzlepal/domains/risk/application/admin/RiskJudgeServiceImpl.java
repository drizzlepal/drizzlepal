package com.drizzlepal.domains.risk.application.admin;

import java.time.LocalDateTime;
import java.util.UUID;

import com.drizzlepal.domains.risk.domain.model.RiskEvent;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngine;
import com.drizzlepal.domains.risk.domain.valueobject.RiskDecisionResult;

/**
 * 风险判定服务实现：调用 RiskEngine 执行判定，并将结果持久化为风险事件。
 */
public class RiskJudgeServiceImpl implements RiskJudgeService {

    private final RiskEngine riskEngine;
    private final RiskEventRepository eventRepository;

    public RiskJudgeServiceImpl(RiskEngine riskEngine, RiskEventRepository eventRepository) {
        this.riskEngine = riskEngine;
        this.eventRepository = eventRepository;
    }

    @Override
    public RiskDecisionResult judge(String scene, String userId, String identifier, String ip,
            String deviceId, String traceId, String extraParams) {
        RiskDecisionResult result = riskEngine.judge(scene, userId, identifier, ip, deviceId,
                extraParams);

        // 持久化风险事件
        String id = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        RiskEvent event = new RiskEvent(id, scene, traceId, userId, identifier, ip, deviceId,
                result.score(), result.level().name(), result.decision().name(),
                result.hitRuleCodes() == null ? "[]" : result.hitRuleCodes().toString(),
                result.message(), now, now, userId);
        eventRepository.save(event);

        return result;
    }
}
