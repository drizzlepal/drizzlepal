package com.drizzlepal.domains.risk.infrastructure.controller.admin;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.risk.application.admin.RiskEventQueryService;
import com.drizzlepal.domains.risk.domain.query.RiskEventQuery;
import com.drizzlepal.domains.risk.infrastructure.controller.dto.RiskEventPageResponse;
import com.drizzlepal.domains.risk.infrastructure.controller.dto.RiskEventResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 风险事件查询控制器：分页查询风险事件，支持按场景/等级/决策/时间范围/关键字筛选。
 */
@Tag(name = "风险事件查询")
@RestController
@RequestMapping("/api/admin/risk/events")
public class RiskEventController extends AbstractInfrastructureController {

    private final RiskEventQueryService eventQueryService;

    public RiskEventController(RiskEventQueryService eventQueryService) {
        this.eventQueryService = eventQueryService;
    }

    @Operation(summary = "分页查询风险事件")
    @GetMapping
    public ResponseEntity<RiskEventPageResponse> pageEvents(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime timeFrom,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime timeTo,
            @RequestParam(required = false) String scene,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String decision,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String identifier,
            @RequestParam(required = false) String traceId,
            @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/risk/events page={} size={} scene={} decision={}",
                page, size, scene, decision);
        RiskEventQuery query = new RiskEventQuery(page, size, timeFrom,
                        timeTo, scene, riskLevel, decision, userId, identifier, traceId, keyword);
        com.drizzlepal.domains.common.domain.structure.PageResult<com.drizzlepal.domains.risk.domain.model.RiskEvent> result =
                eventQueryService.pageEvents(query);
        return ResponseEntity.ok(new RiskEventPageResponse(result.getRecords().stream()
                .map(this::toResponse).toList(), result.getTotal(), result.getPage(),
                result.getSize()));
    }

    private RiskEventResponse toResponse(com.drizzlepal.domains.risk.domain.model.RiskEvent event) {
        return new RiskEventResponse(event.id(), event.scene(), event.traceId(), event.userId(),
                event.identifier(), event.ip(), event.deviceId(), event.riskScore(),
                event.riskLevel(), event.decision(), event.hitRuleCodesJson(), event.message(),
                event.occurredAt(), event.createdAt());
    }
}
