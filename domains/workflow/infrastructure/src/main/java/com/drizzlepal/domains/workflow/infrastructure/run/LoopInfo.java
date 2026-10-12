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

    final Set<String> nodes;
    final String header;
    final List<BackEdge> backEdges;
    final List<WorkflowEdgeSpec> exitEdges;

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
