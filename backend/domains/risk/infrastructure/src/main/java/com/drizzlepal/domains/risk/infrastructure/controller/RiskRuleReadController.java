package com.drizzlepal.domains.risk.infrastructure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.risk.application.service.RiskAdminService;
import com.drizzlepal.domains.risk.application.service.RuleStats;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 风控规则管理控制器（只读别名，供前端调用统计与列表）。
 */
@Tag(name = "风控规则管理")
@RestController
@RequestMapping("/api/admin/risk")
public class RiskRuleReadController implements InfrastructureController {

    private final RiskAdminService riskAdminService;

    public RiskRuleReadController(RiskAdminService riskAdminService) {
        this.riskAdminService = riskAdminService;
    }

    @Operation(summary = "风控规则统计")
    @GetMapping("/rules/stats")
    public ResponseEntity<RuleStats> stats() {
        return ResponseEntity.ok(riskAdminService.stats());
    }
}
