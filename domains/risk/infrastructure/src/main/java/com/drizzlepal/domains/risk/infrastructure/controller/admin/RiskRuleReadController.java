package com.drizzlepal.domains.risk.infrastructure.controller.admin;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.risk.application.admin.RiskAdminService;
import com.drizzlepal.domains.risk.application.admin.RuleStats;
import com.drizzlepal.domains.risk.infrastructure.controller.dto.RiskRulePageResponse;
import com.drizzlepal.domains.risk.infrastructure.controller.dto.RiskRuleResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 风控规则管理控制器（只读别名，供前端调用统计与列表）。
 */
@Tag(name = "风控规则管理")
@RestController
@RequestMapping("/api/admin/risk")
public class RiskRuleReadController extends AbstractInfrastructureController {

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
