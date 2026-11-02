package com.drizzlepal.domains.risk.infrastructure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.risk.application.service.RiskAppService;
import com.drizzlepal.domains.risk.application.dto.RuleStatsAppDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 风控规则管理控制器（只读别名，供前端调用统计与列表）。
 */
@Tag(name = "风控规则管理")
@RestController
@RequestMapping("/api/admin/risk")
public class RiskRuleReadInfraController implements InfrastructureController {

    private final RiskAppService riskAdminService;

    public RiskRuleReadInfraController(RiskAppService riskAdminService) {
        this.riskAdminService = riskAdminService;
    }

    @Operation(summary = "风控规则统计")
    @AuditLog(module = "risk-rule", action = "stats", targetType = "rule")
    @GetMapping("/rules/stats")
    public ResponseEntity<RuleStatsAppDto> stats() {
        LogUtils.interfaceLog("接口调用 GET /api/admin/risk/rules/stats stats");
        return ResponseEntity.ok(riskAdminService.stats());
    }
}
