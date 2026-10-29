package com.drizzlepal.domains.risk.api.result;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/**
 * 风险判定应用结果：判定决策、风险等级、风险分、命中规则码与拒绝原因。
 */
public record RiskJudgeRpcApiResult(String decision, String level, int score,
        String hitRuleCodesJson, String message, String traceId) implements RpcApiResult {

    private static final long serialVersionUID = 1L;
}
