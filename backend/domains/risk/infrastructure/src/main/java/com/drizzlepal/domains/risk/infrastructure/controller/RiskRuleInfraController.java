package com.drizzlepal.domains.risk.infrastructure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.risk.application.service.RiskAppService;
import com.drizzlepal.domains.risk.infrastructure.controller.response.RiskRulePageInfraResult;
import com.drizzlepal.domains.risk.infrastructure.controller.response.RiskRuleInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 风控规则管理控制器：规则 CRUD、启停、删除、分页查询与统计（只读/写）。
 */
@Tag(name = "风控规则管理")
@RestController
@RequestMapping("/api/admin/risk/rules")
public class RiskRuleInfraController implements InfrastructureController {

    private final RiskAppService riskAdminService;

    private final TokenContextProvider tokenContextProvider;

    public RiskRuleInfraController(RiskAppService riskAdminService, TokenContextProvider tokenContextProvider) {
        this.riskAdminService = riskAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /** 分页查询风控规则。 */
    @Operation(summary = "分页查询风控规则")
    @AuditLog(module = "risk-rule", action = "pageRules", targetType = "rule")
    @GetMapping
    public ResponseEntity<RiskRulePageInfraResult> pageRules(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String code,
            @RequestParam(required = false) String name, @RequestParam(required = false) String scene,
            @RequestParam(required = false) String status) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/risk/rules page={} size={} scene={} status={}", page, size, scene,
                status);
        PageResult<com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj> result = riskAdminService
                .page(code, name, scene, status, page, size);
        return ResponseEntity
                .ok(new RiskRulePageInfraResult(result.getRecords().stream().map(this::toResponse).toList(),
                        result.getTotal(), result.getPage(), result.getSize()));
    }

    /** 新建风控规则。 */
    @Operation(summary = "新建风控规则")
    @AuditLog(module = "risk-rule", action = "create", targetType = "rule")
    @PostMapping
    public ResponseEntity<RiskRuleInfraResult> createRule(@RequestParam String code, @RequestParam String name,
            @RequestParam String scene, @RequestParam int priority, @RequestParam String conditionsJson,
            @RequestParam String action, @RequestParam(required = false) String message,
            @RequestParam String operatorId) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/risk/rules code={} scene={} priority={}", code, scene, priority);
        com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj rule = riskAdminService.create(code,
                name, scene, priority, conditionsJson, action, message, operatorId);
        return ResponseEntity.ok(toResponse(rule));
    }

    @Operation(summary = "启用风控规则")
    @AuditLog(module = "risk-rule", action = "enable", targetType = "rule")
    @PutMapping("/{id}/enable")
    public ResponseEntity<Void> enableRule(@PathVariable String id, @RequestParam String operatorId) {
        riskAdminService.enable(id, operatorId);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "停用风控规则")
    @AuditLog(module = "risk-rule", action = "disable", targetType = "rule")
    @PutMapping("/{id}/disable")
    public ResponseEntity<Void> disableRule(@PathVariable String id, @RequestParam String operatorId) {
        riskAdminService.disable(id, operatorId);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "删除风控规则")
    @AuditLog(module = "risk-rule", action = "delete", targetType = "rule")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRule(@PathVariable String id) {
        riskAdminService.delete(id);
        return ResponseEntity.ok().build();
    }

    /** 查询风控规则详情。 */
    @Operation(summary = "查询风控规则详情")
    @AuditLog(module = "risk-rule", action = "ruleDetail", targetType = "rule")
    @GetMapping("/{id}")
    public ResponseEntity<RiskRuleInfraResult> ruleDetail(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/risk/rules/{id} id={}", id);
        com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj rule = riskAdminService.detail(id);
        return ResponseEntity.ok(toResponse(rule));
    }

    private RiskRuleInfraResult toResponse(
            com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj rule) {
        return new RiskRuleInfraResult(rule.id(), rule.code(), rule.name(), rule.scene(), rule.priority(),
                rule.conditionsJson(), rule.action(), rule.message(), rule.status(), rule.createdAt(), rule.updatedAt(),
                rule.createdBy(), rule.updatedBy());
    }
}
