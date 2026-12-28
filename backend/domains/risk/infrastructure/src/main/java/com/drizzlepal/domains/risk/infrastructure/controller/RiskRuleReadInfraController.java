package com.drizzlepal.domains.risk.infrastructure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;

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

    /** 风险规则应用服务。 */
    private final RiskAppService riskAdminService;

    /** 构造风控规则管理控制器（只读别名，供前端调用统计与列表）。 */
    public RiskRuleReadInfraController(RiskAppService riskAdminService) {
        this.riskAdminService = riskAdminService;
    }

    /** 统计。 */
    @Operation(summary = "风控规则统计")
    @TraceLog
    @GetMapping("/rules/stats")
    @RequirePermission("api.admin.risk.rules.stats")
    public ResponseEntity<RuleStatsAppDto> stats() {

        return ResponseEntity.ok(riskAdminService.stats());
    }
}
