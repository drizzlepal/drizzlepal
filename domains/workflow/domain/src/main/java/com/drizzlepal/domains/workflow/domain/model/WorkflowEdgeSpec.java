package com.drizzlepal.domains.workflow.domain.model;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 流程图有向边：由 {@code from} 节点指向 {@code to} 节点，可携带可选的条件表达式。
 *
 * <p>
 * {@code condition} 为空时该边恒被选中（默认分支，可多条并行）；非空时为针对上游节点输出的表达式， 仅当求值为 true 时才走该边。
 * 分支语义采用「无条件边 ∪ 条件命中边」：只要有至少一条无条件边，下游即在节点成功后恒被调度； 仅用「条件边」时便可表达排他路由（LLM
 * Router/决策后二选一）。
 * </p>
 */
public class WorkflowEdgeSpec implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String from;

    private final String to;

    private final String condition;

    /**
     * 构造流程图有向边。
     *
     * @param from
     *        来源节点标识
     * @param to
     *        目标节点标识
     * @param condition
     *        可选条件表达式（对上游节点输出求值），可为 null 表示恒命中
     */
    @JsonCreator
    public WorkflowEdgeSpec(@JsonProperty("from") String from, @JsonProperty("to") String to,
            @JsonProperty("condition") String condition) {
        if (from == null || from.isBlank() || to == null || to.isBlank()) {
            throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException("边必须指定来源与目标节点");
        }
        this.from = from;
        this.to = to;
        this.condition = condition == null || condition.isBlank() ? null : condition;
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

    /**
     * 是否有条件表达式（空表达式边视为无条件默认分支）。
     *
     * @return 是否约束条件
     */
    public boolean hasCondition() {
        return condition != null;
    }
}