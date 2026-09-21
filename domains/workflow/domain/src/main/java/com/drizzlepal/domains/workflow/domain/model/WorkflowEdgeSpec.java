package com.drizzlepal.domains.workflow.domain.model;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 流程图有向边：由 {@code from} 节点指向 {@code to} 节点，可携带可选的条件表达式。
 *
 * <p>
 * {@code condition} 为空时该边恒被选中（默认分支，可多条并行）；非空时为针对上游节点输出的表达式， 仅当求值为 true 时才走该边。
 * 分支语义采用「无条件边 ∪ 条件命中边」：只要有至少一条无条件边，下游即在节点成功后恒被调度； 仅用「条件边」时便可表达排他路由（LLM
 * Router/决策后二选一）。
 * </p>
 *
 * <p>
 * {@code loopControl} 仅在该边闭合一个环（指向图上更早已执行的节点）时需要。 必须包含 maxIterations 和/或
 * maxWallClockSeconds 作为工程终止保证。 onExhausted 指定上限触发时强制跳转的节点。
 * </p>
 */
public class WorkflowEdgeSpec implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String from;

    private final String to;

    private final String condition;

    private final LoopControl loopControl;

    /**
     * 回边的工程终止控制参数。 只有当这条边在拓扑上形成环（指向已执行节点）时才需填写。
     */
    public record LoopControl(Integer maxIterations, Integer maxWallClockSeconds, Integer pollIntervalSeconds,
            String onExhausted) implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 紧凑构造器：校验至少设置一种上界。
         */
        public LoopControl {
            if (maxIterations == null && maxWallClockSeconds == null) {
                throw new IllegalArgumentException("LoopControl 必须至少设置 maxIterations 或 maxWallClockSeconds 之一");
            }
            if (maxIterations != null && maxIterations < 1) {
                throw new IllegalArgumentException("maxIterations 必须 >= 1");
            }
            if (maxWallClockSeconds != null && maxWallClockSeconds < 1) {
                throw new IllegalArgumentException("maxWallClockSeconds 必须 >= 1");
            }
            if (pollIntervalSeconds != null && pollIntervalSeconds < 0) {
                throw new IllegalArgumentException("pollIntervalSeconds 不能为负数");
            }
        }
    }

    /**
     * 构造流程图有向边。
     *
     * @param from
     *        来源节点标识
     * @param to
     *        目标节点标识
     * @param condition
     *        可选条件表达式（对上游节点输出求值），可为 null 表示恒命中
     * @param loopControl
     *        可选回边控制参数，仅当边闭合环时需要
     */
    @JsonCreator
    public WorkflowEdgeSpec(@JsonProperty("from") String from, @JsonProperty("to") String to,
            @JsonProperty("condition") String condition, @JsonProperty("loopControl") LoopControl loopControl) {
        if (from == null || from.isBlank() || to == null || to.isBlank()) {
            throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException("边必须指定来源与目标节点");
        }
        this.from = from;
        this.to = to;
        this.condition = condition == null || condition.isBlank() ? null : condition;
        this.loopControl = loopControl;
    }

    /** 兼容旧版无 loopControl 的构造。 */
    public WorkflowEdgeSpec(String from, String to, String condition) {
        this(from, to, condition, null);
    }

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public String getCondition() {
        return condition;
    }

    public LoopControl getLoopControl() {
        return loopControl;
    }

    /** 是否为回边（携带 loopControl）。 */
    @JsonIgnore
    public boolean isBackEdge() {
        return loopControl != null;
    }

    /** 是否有条件表达式（空表达式边视为无条件默认分支）。 */
    @JsonIgnore
    public boolean hasCondition() {
        return condition != null;
    }
}