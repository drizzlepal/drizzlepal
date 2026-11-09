package com.drizzlepal.domains.risk.infrastructure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.annotation.TraceLog;

import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.risk.application.service.RiskJudgeAppService;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskDecisionResultDomainValueObj;
import com.drizzlepal.domains.risk.infrastructure.controller.response.RiskJudgeInfraResult;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 风险判定控制器：业务域调用进行风控判定，CHALLENGE 决策时返回 captchaId，前端弹出图形验证码。
 */
@Tag(name = "风险判定")
@RestController
@RequestMapping("/api/risk")
public class RiskJudgeInfraController implements InfrastructureController {

    /**
     * 风险判定应用服务。
     */
    private final RiskJudgeAppService riskJudgeService;

    /** 构造风险判定控制器：业务域调用进行风控判定，CHALLENGE 决策时返回 captchaId，前端弹出图形验证码。 */
    public RiskJudgeInfraController(RiskJudgeAppService riskJudgeService) {
        this.riskJudgeService = riskJudgeService;
    }

    /** 执行风险判定。 */
    @Operation(summary = "风险判定")
    @TraceLog
    @GetMapping("/judge")
    public ResponseEntity<RiskJudgeInfraResult> judge(@RequestParam String scene,
            @RequestParam(required = false) String userId, @RequestParam(required = false) String identifier,
            @RequestParam(required = false) String ip, @RequestParam(required = false) String deviceId,
            @RequestParam(required = false) String traceId, @RequestParam(required = false) String extraParams) {

        RiskDecisionResultDomainValueObj result = riskJudgeService.judge(scene, userId, identifier, ip, deviceId,
                traceId, extraParams);
        String hitRuleCodesJson;
        try {
            hitRuleCodesJson = new ObjectMapper().writeValueAsString(result.getHitRuleCodes());
        } catch (Exception e) {
            hitRuleCodesJson = "[]";
        }
        RiskJudgeInfraResult response = new RiskJudgeInfraResult(result.getDecision().name(), result.getLevel().name(),
                result.getScore(), hitRuleCodesJson, result.getMessage(), traceId, null);
        return ResponseEntity.ok(response);
    }
}
