package com.drizzlepal.domains.risk.api.result;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/**
 * 风险判定应用结果：判定决策、风险等级、风险分、命中规则码与拒绝原因。
 */
public class RiskJudgeRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 风险判定决策，如 PASS/REJECT
     */
    private final String decision;

    /**
     * 风险等级
     */
    private final String level;

    /**
     * 风险分数
     */
    private final int score;

    /**
     * 命中规则码 JSON 数组
     */
    private final String hitRuleCodesJson;

    /**
     * 结果消息或拒绝原因
     */
    private final String message;

    /**
     * 调用链追踪 ID
     */
    private final String traceId;

    /**
     * 构造风险判定应用结果。
     *
     * @param decision        风险判定决策，如 PASS/REJECT
     * @param level           风险等级
     * @param score           风险分数
     * @param hitRuleCodesJson 命中规则码 JSON 数组
     * @param message         结果消息或拒绝原因
     * @param traceId         调用链追踪 ID
     */
    public RiskJudgeRpcApiResult(String decision, String level, int score, String hitRuleCodesJson, String message,
            String traceId) {
        this.decision = decision;
        this.level = level;
        this.score = score;
        this.hitRuleCodesJson = hitRuleCodesJson;
        this.message = message;
        this.traceId = traceId;
    }

    /** 获取风险决策结果。 */
    public String getDecision() {
        return decision;
    }

    /** 获取风险等级。 */
    public String getLevel() {
        return level;
    }

    /** 获取风险得分。 */
    public int getScore() {
        return score;
    }

    /** 获取命中规则代码 JSON。 */
    public String getHitRuleCodesJson() {
        return hitRuleCodesJson;
    }

    /** 获取错误消息。 */
    public String getMessage() {
        return message;
    }

    /** 获取链路追踪 ID。 */
    public String getTraceId() {
        return traceId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RiskJudgeRpcApiResult that = (RiskJudgeRpcApiResult) o;
        return score == that.score && decision.equals(that.decision) && level.equals(that.level)
                && hitRuleCodesJson.equals(that.hitRuleCodesJson) && message.equals(that.message)
                && traceId.equals(that.traceId);
    }

    @Override
    public int hashCode() {
        int result = decision.hashCode();
        result = 31 * result + level.hashCode();
        result = 31 * result + score;
        result = 31 * result + hitRuleCodesJson.hashCode();
        result = 31 * result + message.hashCode();
        result = 31 * result + traceId.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "RiskJudgeRpcApiResult{decision='" + decision + "', level='" + level + "', score=" + score
                + ", hitRuleCodesJson='" + hitRuleCodesJson + "', message='" + message + "', traceId='" + traceId + "'}";
    }

}
