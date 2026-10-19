package com.drizzlepal.domains.risk.api.command;

import java.io.Serializable;

/**
 * 风险判定应用结果：判定决策、风险等级、风险分、命中规则码与拒绝原因。
 */
public record ApiRiskJudgeResult(String decision, String level, int score,
        String hitRuleCodesJson, String message, String traceId) implements Serializable {

    private static final long serialVersionUID = 1L;
}
