package com.drizzlepal.domains.workflow.domain.model;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/** 流程图有向边：由 {from} 节点指向 {to} 节点。 */
public class WorkflowEdgeSpec implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String from;

    private final String to;

    /**
     * 构造流程图有向边。
     *
     * @param from
     *        来源节点标识
     * @param to
     *        目标节点标识
     */
    @JsonCreator
    public WorkflowEdgeSpec(@JsonProperty("from") String from, @JsonProperty("to") String to) {
        if (from == null || from.isBlank() || to == null || to.isBlank()) {
            throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException("边必须指定来源与目标节点");
        }
        this.from = from;
        this.to = to;
    }

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }
}