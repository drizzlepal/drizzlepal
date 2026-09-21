package com.drizzlepal.domains.workflow.domain.model.aggregate;

import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowInstanceException;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 工作流实例聚合生命周期与节点调度状态测试。
 */
class WorkflowInstanceTest {

    private WorkflowNodeSpec node(String key, WorkflowNodeType type) {
        return new WorkflowNodeSpec(key, nodeText(key), type, Map.of());
    }

    private String nodeText(String key) {
        return "节点" + key;
    }

    private WorkflowInstance linearInstance() {
        WorkflowGraph graph = new WorkflowGraph(
                List.of(node("START", WorkflowNodeType.STATIC_TASK), node("APPROVAL", WorkflowNodeType.MANUAL),
                        node("REFUND", WorkflowNodeType.HTTP)),
                List.of(new WorkflowEdgeSpec("START", "APPROVAL", null),
                        new WorkflowEdgeSpec("APPROVAL", "REFUND", "steps.APPROVAL.output.approve == true")));
        return WorkflowInstance.create("wf-1", "refund", "退款流程", WorkflowTriggerSource.MANUAL, "u-1", graph);
    }

    @Test
    void shouldInitializeAllNodesPending() {
        WorkflowInstance instance = linearInstance();
        TestIo.input("nodeCount", instance.getNodeExecutionList().size());
        TestIo.output("status", instance.getStatus());
        assertEquals(WorkflowInstanceStatus.RUNNING, instance.getStatus());
        assertEquals(3, instance.getNodeExecutionList().size());
        assertTrue(instance.getNodeExecutionList().stream()
                .allMatch(e -> e.getStatus() == WorkflowNodeExecutionStatus.PENDING));
        assertTrue(instance.canExecuteNode("START"));
        assertFalse(instance.canExecuteNode("APPROVAL"));
    }

    @Test
    void shouldExposeSucceededOutputAsContext() {
        WorkflowInstance instance = linearInstance();
        instance.startNodeExecution("START");
        instance.completeNodeExecution("START", Map.of("result", "order-ok"));
        TestIo.input("nodeKey", "START");
        TestIo.output("contextResult", instance.contextSnapshot().get("START"));
        assertTrue(instance.canExecuteNode("APPROVAL"));
        assertFalse(instance.canExecuteNode("REFUND"));
        assertEquals(Map.of("result", "order-ok"), instance.contextSnapshot().get("START"));
    }

    @Test
    void shouldRouteRejectOutcomeThroughConditionalEdge() {
        WorkflowInstance instance = linearInstance();
        instance.startNodeExecution("START");
        instance.completeNodeExecution("START", Map.of("result", "order-ok"));
        instance.startNodeExecution("APPROVAL");
        instance.blockNodeExecution("APPROVAL");
        instance.approveNodeExecution("APPROVAL", false, "不符合退款条件", Map.of());
        instance.evaluateStatus();
        TestIo.input("approve", false);
        TestIo.output("approvalOutput", instance.getNodeExecution("APPROVAL").getOutput());
        TestIo.output("status", instance.getStatus());
        assertEquals(WorkflowInstanceStatus.RUNNING, instance.getStatus());
        assertEquals(false, instance.getNodeExecution("APPROVAL").getOutput().get("approve"));
        assertEquals("不符合退款条件", instance.getNodeExecution("APPROVAL").getOutput().get("comment"));
    }

    @Test
    void shouldCancelNonTerminalNodesAndInstance() {
        WorkflowInstance instance = linearInstance();
        instance.startNodeExecution("START");
        instance.completeNodeExecution("START", Map.of("result", "x"));
        instance.cancel();
        TestIo.input("activeBefore", 2);
        TestIo.output("status", instance.getStatus());
        assertEquals(WorkflowInstanceStatus.CANCELLED, instance.getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("START").getStatus());
        assertTrue(instance.getNodeExecutionList().stream()
                .filter(e -> e.getStatus() != WorkflowNodeExecutionStatus.SUCCEEDED)
                .allMatch(e -> e.getStatus() == WorkflowNodeExecutionStatus.CANCELLED));
        assertThrows(WorkflowInstanceException.class, instance::cancel);
    }

    @Test
    void shouldEvaluateTerminalStatus() {
        WorkflowInstance instance = linearInstance();
        for (var spec : instance.getGraph().getNodes()) {
            instance.startNodeExecution(spec.getKey());
            instance.completeNodeExecution(spec.getKey(), Map.of("done", true));
        }
        instance.evaluateStatus();
        TestIo.input("allSucceeded", true);
        TestIo.output("status", instance.getStatus());
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, instance.getStatus());
    }

    @Test
    void shouldResetRunningToPendingForRecovery() {
        WorkflowInstance instance = linearInstance();
        instance.startNodeExecution("START");
        instance.resetInterruptedNodes();
        TestIo.input("interrupted", true);
        TestIo.output("status", instance.getNodeExecution("START").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.PENDING, instance.getNodeExecution("START").getStatus());
    }

    @Test
    void shouldRetryOnlyFailedNodesPreservingAttempts() {
        WorkflowInstance instance = linearInstance();
        instance.startNodeExecution("START");
        instance.failNodeExecution("START", "boom");
        instance.retryNodeExecution("START");
        TestIo.input("failed", true);
        TestIo.output("status", instance.getNodeExecution("START").getStatus());
        TestIo.output("attempts", instance.getNodeExecution("START").getAttempts());
        assertEquals(WorkflowNodeExecutionStatus.PENDING, instance.getNodeExecution("START").getStatus());
        assertEquals(1, instance.getNodeExecution("START").getAttempts());
        assertThrows(WorkflowInstanceException.class, () -> instance.retryNodeExecution("START"));
        assertFalse(instance.isTerminal());
    }

    @Test
    void shouldExposeConditionalOutgoingEdges() {
        WorkflowInstance instance = linearInstance();
        List<WorkflowEdgeSpec> edges = instance.getOutgoingEdges("APPROVAL");
        TestIo.input("from", "APPROVAL");
        TestIo.output("edgeCount", edges.size());
        assertEquals(1, edges.size());
        assertTrue(edges.get(0).hasCondition());
        assertEquals("REFUND", edges.get(0).getTo());
    }
}