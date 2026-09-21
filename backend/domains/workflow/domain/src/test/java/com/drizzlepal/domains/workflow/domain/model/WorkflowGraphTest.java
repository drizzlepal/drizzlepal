package com.drizzlepal.domains.workflow.domain.model;

import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 流程图 DAG 结构与边条件校验测试。
 */
class WorkflowGraphTest {

    private WorkflowNodeSpec node(String key) {
        return new WorkflowNodeSpec(key, key, WorkflowNodeType.STATIC_TASK, Map.of());
    }

    @Test
    void shouldRejectEmptyGraph() {
        TestIo.input("nodes", List.of());
        assertThrows(WorkflowGraphException.class, () -> new WorkflowGraph(List.of(), List.of()));
        TestIo.output("rejected", true);
    }

    @Test
    void shouldRejectDuplicateNodeKey() {
        TestIo.input("nodes", List.of(node("A"), node("A")));
        assertThrows(WorkflowGraphException.class, () -> new WorkflowGraph(List.of(node("A"), node("A")), List.of()));
        TestIo.output("rejected", true);
    }

    @Test
    void shouldRejectEdgeToUnknownNode() {
        TestIo.input("edgeFrom", "A");
        TestIo.input("edgeTo", "GHOST");
        assertThrows(WorkflowGraphException.class,
                () -> new WorkflowGraph(List.of(node("A")), List.of(new WorkflowEdgeSpec("A", "GHOST", null))));
        TestIo.output("rejected", true);
    }

    @Test
    void shouldAllowCycle() {
        List<WorkflowEdgeSpec> edges = List.of(new WorkflowEdgeSpec("A", "B", null),
                new WorkflowEdgeSpec("B", "A", null));
        TestIo.input("edges", 2);
        WorkflowGraph graph = new WorkflowGraph(List.of(node("A"), node("B")), edges);
        assertNotNull(graph);
        TestIo.output("accepted", true);
    }

    @Test
    void shouldAllowConditionalDagAndComputeEntryKeys() {
        List<WorkflowNodeSpec> nodes = List.of(node("ANALYZE"), node("SEARCH"), node("ANSWER"));
        List<WorkflowEdgeSpec> edges = List.of(
                new WorkflowEdgeSpec("ANALYZE", "SEARCH", "steps.ANALYZE.output.choice == 'SEARCH'"),
                new WorkflowEdgeSpec("ANALYZE", "ANSWER", "steps.ANALYZE.output.choice == 'ANSWER'"));
        WorkflowGraph graph = new WorkflowGraph(nodes, edges);
        TestIo.input("nodes", nodes.size());
        TestIo.input("edges", edges.size());
        TestIo.output("entries", String.join(",", graph.entryKeys()));
        TestIo.output("edgeCondition", graph.getEdges().get(0).getCondition());
        assertEquals(1, graph.entryKeys().size());
        assertTrue(graph.entryKeys().contains("ANALYZE"));
        assertTrue(graph.getEdges().get(0).hasCondition());
        assertFalse(graph.getEdges().get(1).getCondition().isBlank());
    }

    @Test
    void shouldRejectBlankEdgeEndpointsWhenConditional() {
        assertThrows(WorkflowGraphException.class, () -> new WorkflowEdgeSpec(" ", "B", "#{x == 'y'}"));
        TestIo.input("fromBlank", true);
        TestIo.output("rejected", true);
    }
}