package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;

/**
 * 环执行信息。
 */
class LoopInfo {

    /** 环内节点集合。 */
    final Set<String> nodes;
    /** 环头节点标识。 */
    final String header;
    /** 回边列表（指向环头）。 */
    final List<BackEdge> backEdges;
    /** 出环边列表（环内 → 环外）。 */
    final List<WorkflowEdgeSpec> exitEdges;

    /**
     * 从工作流图中提取指定环集合的执行信息（回边与出环边）。
     *
     * @param nodes 环内节点集合
     * @param header 环头节点标识
     * @param graph 工作流图
     */
    LoopInfo(Set<String> nodes, String header, WorkflowGraph graph) {
        this.nodes = Set.copyOf(nodes);
        this.header = header;
        this.backEdges = new ArrayList<>();
        this.exitEdges = new ArrayList<>();

        for (WorkflowEdgeSpec edge : graph.getEdges()) {
            if (nodes.contains(edge.getFrom()) && nodes.contains(edge.getTo())) {
                if (header.equals(edge.getTo()) && edge.isBackEdge()) {
                    backEdges.add(new BackEdge(edge));
                }
            } else if (nodes.contains(edge.getFrom()) && !nodes.contains(edge.getTo())) {
                exitEdges.add(edge);
            }
        }
    }

    BackEdge getPrimaryBackEdge() {
        return backEdges.isEmpty() ? null : backEdges.get(0);
    }
}
