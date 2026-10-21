package com.drizzlepal.domains.risk.infrastructure.controller.admin;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.risk.application.admin.RiskJudgeService;
import com.drizzlepal.domains.risk.domain.valueobject.RiskDecisionResult;
import com.drizzlepal.domains.risk.infrastructure.controller.dto.RiskJudgeResponse;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 风险判定控制器：业务域调用进行风控判定，CHALLENGE 决策时返回 captchaId，前端弹出图形验证码。
 */
@Tag(name = "风险判定")
@RestController
@RequestMapping("/api/risk")
public class RiskJudgeController extends AbstractInfrastructureController {

    private final RiskJudgeService riskJudgeService;

    public RiskJudgeController(RiskJudgeService riskJudgeService) {
        this.riskJudgeService = riskJudgeService;
    }

    /** 执行风险判定。 */
    @Operation(summary = "风险判定")
    @GetMapping("/judge")
    public ResponseEntity<RiskJudgeResponse> judge(@RequestParam String scene,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String identifier,
            @RequestParam(required = false) String ip,
            @RequestParam(required = false) String deviceId,
            @RequestParam(required = false) String traceId,
            @RequestParam(required = false) String extraParams) {
        LogUtils.interfaceLog("接口调用 GET /api/risk/judge scene={} userId={} identifier={}",
                scene, userId, identifier);
        RiskDecisionResult result = riskJudgeService.judge(scene, userId, identifier, ip,
                deviceId, traceId, extraParams);
        String hitRuleCodesJson;
        try {
            hitRuleCodesJson = new ObjectMapper().writeValueAsString(result.hitRuleCodes());
        } catch (Exception e) {
            hitRuleCodesJson = "[]";
        }
        RiskJudgeResponse response = new RiskJudgeResponse(result.decision().name(),
                result.level().name(), result.score(), hitRuleCodesJson, result.message(),
                traceId, null);
        return ResponseEntity.ok(response);
    }
}
