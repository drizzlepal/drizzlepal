package com.drizzlepal.flink.risk.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 风控决策结果：由 {@code RiskScorer} 依据规则与 CEP 告警生成的最终动作。
 *
 * <p>决策结果通过 Kafka 下发到风控服务异步消费，因此同样是可序列化的 Flink POJO。
 */
public class RiskDecision implements Serializable {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 放行。 */
    public static final String ACTION_ALLOW = "ALLOW";

    /** 标记可疑，仅记录不拦截。 */
    public static final String ACTION_FLAG = "FLAG";

    /** 要求多因子认证。 */
    public static final String ACTION_REQUIRE_MFA = "REQUIRE_MFA";

    /** 要求人工审批。 */
    public static final String ACTION_REQUIRE_APPROVAL = "REQUIRE_APPROVAL";

    /** 直接阻断。 */
    public static final String ACTION_BLOCK = "BLOCK";

    /** 来源事件唯一标识。 */
    private String eventId;

    /** 用户标识。 */
    private String userId;

    /** 决策动作，取值见本类 {@code ACTION_*} 常量。 */
    private String action;

    /** 风险评分，范围 [0, 100]。 */
    private double score;

    /** 决策依据（命中的规则与告警）。 */
    private List<String> reasons = new ArrayList<>();

    /** 决策时间戳（毫秒），沿用触发事件的 {@code tsMs}。 */
    private long tsMs;

    /**
     * Flink POJO 要求的 public 无参构造函数。
     */
    public RiskDecision() {
    }

    /**
     * 获取来源事件唯一标识。
     * @return eventId
     */
    public String getEventId() {
        return eventId;
    }

    /**
     * 设置来源事件唯一标识。
     * @param eventId 事件唯一标识
     */
    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    /**
     * 获取用户标识。
     * @return userId
     */
    public String getUserId() {
        return userId;
    }

    /**
     * 设置用户标识。
     * @param userId 用户标识
     */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /**
     * 获取决策动作（ALLOW/FLAG/REQUIRE_MFA/REQUIRE_APPROVAL/BLOCK）。
     * @return action
     */
    public String getAction() {
        return action;
    }

    /**
     * 设置决策动作（ALLOW/FLAG/REQUIRE_MFA/REQUIRE_APPROVAL/BLOCK）。
     * @param action 决策动作
     */
    public void setAction(String action) {
        this.action = action;
    }

    /**
     * 获取风险评分，范围 [0, 100]。
     * @return score
     */
    public double getScore() {
        return score;
    }

    /**
     * 设置风险评分，范围 [0, 100]。
     * @param score 风险评分
     */
    public void setScore(double score) {
        this.score = score;
    }

    /**
     * 获取决策依据（命中的规则与告警）。
     * @return reasons
     */
    public List<String> getReasons() {
        return reasons;
    }

    /**
     * 设置决策依据，传入 {@code null} 时重置为空列表。
     *
     * @param reasons 决策依据列表
     */
    public void setReasons(List<String> reasons) {
        this.reasons = reasons == null ? new ArrayList<>() : reasons;
    }

    /**
     * 获取决策时间戳（毫秒），沿用触发事件的 tsMs。
     * @return tsMs
     */
    public long getTsMs() {
        return tsMs;
    }

    /**
     * 设置决策时间戳（毫秒），沿用触发事件的 tsMs。
     * @param tsMs 决策时间戳
     */
    public void setTsMs(long tsMs) {
        this.tsMs = tsMs;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RiskDecision)) {
            return false;
        }
        RiskDecision that = (RiskDecision) other;
        return Double.compare(that.score, score) == 0
                && tsMs == that.tsMs
                && Objects.equals(eventId, that.eventId)
                && Objects.equals(userId, that.userId)
                && Objects.equals(action, that.action)
                && Objects.equals(reasons, that.reasons);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventId, userId, action, score, reasons, tsMs);
    }

    @Override
    public String toString() {
        return "RiskDecision{eventId='" + eventId + "', userId='" + userId + "', action='" + action
                + "', score=" + score + ", reasons=" + reasons + ", tsMs=" + tsMs + '}';
    }
}