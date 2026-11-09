package com.drizzlepal.domains.risk.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/**
 * 风险判定响应体：决策/等级/分数/命中规则/原因，CHALLENGE 时携带 captchaId。
 */
public class RiskJudgeInfraResult implements InfrastructureResponse {

    /**
     * 风控决策结果。
     */
    private String decision;

    /**
     * 风险等级。
     */
    private String level;

    /**
     * 风险评分。
     */
    private int score;

    /**
     * 命中规则代码 JSON。
     */
    private String hitRuleCodesJson;

    /**
     * 风控决策描述信息。
     */
    private String message;

    /**
     * 调用链追踪标识。
     */
    private String traceId;

    /**
     * 图形验证码标识，CHALLENGE 决策时返回。
     */
    private String captchaId;

    /** 无参构造。 */
    public RiskJudgeInfraResult() {}

    /** 全参构造。 */
    public RiskJudgeInfraResult(String decision, String level, int score, String hitRuleCodesJson, String message,
            String traceId, String captchaId) {
        this.decision = decision;
        this.level = level;
        this.score = score;
        this.hitRuleCodesJson = hitRuleCodesJson;
        this.message = message;
        this.traceId = traceId;
        this.captchaId = captchaId;
    }

    /** 获取风控决策结果。 */
    public String getDecision() {
        return decision;
    }

    /** 获取风险等级。 */
    public String getLevel() {
        return level;
    }

    /** 获取风险评分。 */
    public int getScore() {
        return score;
    }

    /** 获取命中规则代码 JSON。 */
    public String getHitRuleCodesJson() {
        return hitRuleCodesJson;
    }

    /** 获取风控决策描述信息。 */
    public String getMessage() {
        return message;
    }

    /** 获取调用链追踪标识。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取图形验证码标识，CHALLENGE 决策时返回。 */
    public String getCaptchaId() {
        return captchaId;
    }
}
