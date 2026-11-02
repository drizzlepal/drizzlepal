package com.drizzlepal.domains.risk.infrastructure.controller;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.risk.application.service.RiskEventQueryAppService;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQueryDomainValueObj;
import com.drizzlepal.domains.risk.infrastructure.controller.response.RiskEventPageInfraResult;
import com.drizzlepal.domains.risk.infrastructure.controller.response.RiskEventInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 风险事件查询控制器：分页查询风险事件，支持按场景/等级/决策/时间范围/关键字筛选。
 */
@Tag(name = "风险事件查询")
@RestController
@RequestMapping("/api/admin/risk/events")
public class RiskEventInfraController implements InfrastructureController {

    private final RiskEventQueryAppService eventQueryService;

    public RiskEventInfraController(RiskEventQueryAppService eventQueryService) {
        this.eventQueryService = eventQueryService;
    }

    /** 分页查询风险事件。 */
    @Operation(summary = "分页查询风险事件")
    @AuditLog(module = "risk-event", action = "pageEvents", targetType = "riskEvent")
    @GetMapping
    public ResponseEntity<RiskEventPageInfraResult> pageEvents(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime timeFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime timeTo,
            @RequestParam(required = false) String scene, @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String decision, @RequestParam(required = false) String userId,
            @RequestParam(required = false) String identifier, @RequestParam(required = false) String traceId,
            @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/risk/events page={} size={} scene={} decision={}", page, size, scene,
                decision);
        RiskEventQueryDomainValueObj query = new RiskEventQueryDomainValueObj(page, size, timeFrom, timeTo, scene,
                riskLevel, decision, userId, identifier, traceId, keyword);
        com.drizzlepal.domains.common.domain.repository.PageResult<com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj> result = eventQueryService
                .pageEvents(query);
        return ResponseEntity
                .ok(new RiskEventPageInfraResult(result.getRecords().stream().map(this::toResponse).toList(),
                        result.getTotal(), result.getPage(), result.getSize()));
    }

    private RiskEventInfraResult toResponse(
            com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj event) {
        return new RiskEventInfraResult(event.id(), event.scene(), event.traceId(), event.userId(), event.identifier(),
                event.ip(), event.deviceId(), event.riskScore(), event.riskLevel(), event.decision(),
                event.hitRuleCodesJson(), event.message(), event.occurredAt(), event.createdAt());
    }
}
