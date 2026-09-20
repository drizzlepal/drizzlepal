package com.drizzlepal.domains.workflow.domain.model;

import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowDefinition;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowDefinitionId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * LOOP 节点（循环容器）图结构递归校验测试。
 */
class WorkflowLoopGraphTest {

    private WorkflowNodeSpec agent(String key) {
        return new WorkflowNodeSpec(key, key, WorkflowNodeType.AGENT, Map.of());
    }

    private WorkflowNodeSpec manual(String key) {
        return new WorkflowNodeSpec(key, key, WorkflowNodeType.MANUAL, Map.of());
    }

    private WorkflowNodeSpec loop(String key, int maxIterations, WorkflowGraph body) {
        return new WorkflowNodeSpec(key, key, Map.of("maxIterations", maxIterations), body);
    }

    @Test
    void shouldAllowNestedLoopBody() {
        WorkflowGraph innerBody = new WorkflowGraph(List.of(agent("a1")), List.of());
        WorkflowNodeSpec innerLoopNode = loop("loop2", 3, innerBody);
        WorkflowGraph outerBody = new WorkflowGraph(List.of(agent("a0"), innerLoopNode), List.of());
        WorkflowGraph root = new WorkflowGraph(List.of(loop("loop1", 5, outerBody)), List.of());

        TestIo.input("nestingDepth", 2);
        TestIo.output("accepted", true);
        TestIo.output("maxNestingDepth", root.maxNestingDepth());
        assertEquals(2, root.maxNestingDepth());
    }

    @Test
    void shouldRejectBodyOnNonLoopNode() {
        WorkflowGraph body = new WorkflowGraph(List.of(agent("a1")), List.of());
        WorkflowNodeSpec invalid = new WorkflowNodeSpec("a0", "a0", WorkflowNodeType.AGENT, Map.of(), null, null, body,
                0, 0);

        TestIo.input("nodeType", WorkflowNodeType.AGENT);
        TestIo.output("rejected", true);
        assertThrows(WorkflowGraphException.class, () -> new WorkflowGraph(List.of(invalid), List.of()));
    }

    @Test
    void shouldRejectLoopWithNullBody() {
        WorkflowNodeSpec invalid = new WorkflowNodeSpec("loop1", "loop1", Map.of("maxIterations", 3), null);

        TestIo.input("body", "null");
        TestIo.output("rejected", true);
        assertThrows(WorkflowGraphException.class, () -> new WorkflowGraph(List.of(invalid), List.of()));
    }

    @Test
    void shouldRejectLoopWithEmptyBody() {
        // WorkflowGraph 构造函数本身拒绝空节点列表，因此“空 body”只能以 null 形式出现；
        // 这里同时锁定两条防线：WorkflowGraph 拒绝空图 + LOOP 拒绝 null body。
        TestIo.input("emptyGraphNodes", 0);
        TestIo.output("rejected", true);
        assertThrows(WorkflowGraphException.class, () -> new WorkflowGraph(List.of(), List.of()));
        assertThrows(WorkflowGraphException.class,
                () -> new WorkflowGraph(List.of(new WorkflowNodeSpec("loop1", "loop1", Map.of(), null)), List.of()));
    }

    @Test
    void shouldRejectLoopWithoutMaxIterations() {
        WorkflowGraph body = new WorkflowGraph(List.of(agent("a1")), List.of());
        WorkflowNodeSpec invalid = new WorkflowNodeSpec("loop1", "loop1", Map.of(), body);

        TestIo.input("maxIterations", "missing");
        TestIo.output("rejected", true);
        assertThrows(WorkflowGraphException.class, () -> new WorkflowGraph(List.of(invalid), List.of()));
    }

    @Test
    void shouldRejectOutOfRangeMaxIterations() {
        WorkflowGraph body = new WorkflowGraph(List.of(agent("a1")), List.of());

        TestIo.input("maxIterations", 0);
        TestIo.input("maxIterationsLimit", WorkflowGraph.MAX_ITERATIONS_LIMIT);
        TestIo.output("rejected", true);
        assertThrows(WorkflowGraphException.class, () -> new WorkflowGraph(List.of(loop("loop1", 0, body)), List.of()));
        assertThrows(WorkflowGraphException.class,
                () -> new WorkflowGraph(List.of(loop("loop1", WorkflowGraph.MAX_ITERATIONS_LIMIT + 1, body)),
                        List.of()));
    }

    @Test
    void shouldRejectCycleInsideLoopBody() {
        List<WorkflowEdgeSpec> cycle = List.of(new WorkflowEdgeSpec("a1", "a2", null),
                new WorkflowEdgeSpec("a2", "a1", null));

        TestIo.input("bodyCycle", true);
        TestIo.output("rejected", true);
        // 子图在自身构造时即完成 DAG 校验，因此环在 body 构造阶段就被拒绝
        assertThrows(WorkflowGraphException.class, () -> new WorkflowGraph(List.of(agent("a1"), agent("a2")), cycle));
    }

    @Test
    void shouldEstimateExpandedNodeCountWithNestedLoops() {
        WorkflowGraph innerBody = new WorkflowGraph(List.of(agent("a1"), agent("a2")), List.of());
        WorkflowNodeSpec innerLoopNode = loop("loop2", 4, innerBody);
        WorkflowGraph outerBody = new WorkflowGraph(List.of(agent("a0"), innerLoopNode), List.of());
        WorkflowGraph root = new WorkflowGraph(List.of(loop("loop1", 5, outerBody)), List.of());

        // loop2 = 4 * 2 = 8；outerBody = 1 + 8 = 9；loop1 = 5 * 9 = 45
        long expanded = root.estimateExpandedNodeCount();
        TestIo.input("maxIterations", "5,4");
        TestIo.input("bodyNodes", "1,2");
        TestIo.output("expanded", expanded);
        assertEquals(45L, expanded);
    }

    @Test
    void shouldRejectPublishWhenExpandedNodeCountTooLarge() {
        WorkflowGraph l3 = new WorkflowGraph(
                List.of(loop("loop3", 50, new WorkflowGraph(List.of(agent("a")), List.of()))), List.of());
        WorkflowGraph l2 = new WorkflowGraph(List.of(loop("loop2", 50, l3)), List.of());
        WorkflowGraph l1 = new WorkflowGraph(List.of(loop("loop1", 50, l2)), List.of());
        WorkflowDefinition definition = new WorkflowDefinition(new WorkflowDefinitionId("d1"), "code", "name", null,
                WorkflowDefinitionStatus.DRAFT, l1);

        TestIo.input("expanded", l1.estimateExpandedNodeCount());
        TestIo.input("limit", WorkflowGraph.MAX_EXPANDED_NODE_COUNT);
        TestIo.output("rejected", true);
        assertTrue(l1.estimateExpandedNodeCount() > WorkflowGraph.MAX_EXPANDED_NODE_COUNT);
        assertThrows(WorkflowGraphException.class, definition::publish);
    }

    @Test
    void shouldDetectManualInsideNestedLoopBody() {
        WorkflowGraph innerBody = new WorkflowGraph(List.of(manual("m1")), List.of());
        WorkflowNodeSpec innerLoopNode = loop("loop2", 2, innerBody);
        WorkflowGraph outerBody = new WorkflowGraph(List.of(agent("a0"), innerLoopNode), List.of());
        WorkflowGraph root = new WorkflowGraph(List.of(loop("loop1", 2, outerBody)), List.of());

        TestIo.input("manualAtDepth", 2);
        TestIo.output("containsManual", root.containsNodeType(WorkflowNodeType.MANUAL));
        TestIo.output("containsHttp", root.containsNodeType(WorkflowNodeType.HTTP));
        assertTrue(root.containsNodeType(WorkflowNodeType.MANUAL));
        assertFalse(root.containsNodeType(WorkflowNodeType.HTTP));
    }
}
