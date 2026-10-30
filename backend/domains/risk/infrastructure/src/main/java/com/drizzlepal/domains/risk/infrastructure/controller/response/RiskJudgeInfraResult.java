package com.drizzlepal.domains.risk.infrastructure.controller.response;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/**
 * 风险判定响应体：决策/等级/分数/命中规则/原因，CHALLENGE 时携带 captchaId。
 */
public  class RiskJudgeInfraResult implements InfrastructureResponse {

    private String decision;

    private String level;

    private int score;

    private String hitRuleCodesJson;

    private String message;

    private String traceId;

    private String captchaId;

    /** 无参构造。 */
    public RiskJudgeInfraResult () {}

    /** 全参构造。 */
    public RiskJudgeInfraResult (String decision, String level, int score, String hitRuleCodesJson, String message,
            String traceId, String captchaId) {
        this.decision = decision;
        this.level = level;
        this.score = score;
        this.hitRuleCodesJson = hitRuleCodesJson;
        this.message = message;
        this.traceId = traceId;
        this.captchaId = captchaId;
    }

    public String getDecision() {
        return decision;
    }

    public String getLevel() {
        return level;
    }

    public int getScore() {
        return score;
    }

    public String getHitRuleCodesJson() {
        return hitRuleCodesJson;
    }

    public String getMessage() {
        return message;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getCaptchaId() {
        return captchaId;
    }
}
