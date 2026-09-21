package com.drizzlepal.domains.workflow.domain.model.valueobject;

import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 节点执行值对象状态迁移与重试计数测试。
 */
class WorkflowNodeExecutionTest {

    @Test
    void shouldTrackAttemptsAcrossRuns() {
        WorkflowNodeExecution execution = WorkflowNodeExecution.createPending("A", "节点A", "STATIC_TASK", Map.of());
        TestIo.input("nodeKey", "A");
        execution = execution.markRunning();
        assertEquals(1, execution.getAttempts());
        execution = execution.markRunning();
        assertEquals(2, execution.getAttempts());
        TestIo.output("attempts", execution.getAttempts());
        assertEquals(WorkflowNodeExecutionStatus.RUNNING, execution.getStatus());
    }

    @Test
    void shouldKeepAttemptsAfterPendingReset() {
        WorkflowNodeExecution execution = WorkflowNodeExecution.createPending("A", "节点A", "STATIC_TASK", Map.of());
        execution = execution.markRunning().markFailed("boom");
        TestIo.input("attemptsBefore", execution.getAttempts());
        assertEquals(1, execution.getAttempts());
        WorkflowNodeExecution reset = execution.markPending();
        TestIo.output("attemptsAfterReset", reset.getAttempts());
        assertEquals(1, reset.getAttempts());
        assertEquals(WorkflowNodeExecutionStatus.PENDING, reset.getStatus());
        assertNull(reset.getError());
        assertTrue(reset.getOutput().isEmpty());
    }

    @Test
    void shouldMarkSucceededWithOutputAndTerminalFlags() {
        WorkflowNodeExecution execution = WorkflowNodeExecution.createPending("A", "节点A", "HTTP", Map.of());
        Map<String, Object> output = Map.of("statusCode", 200);
        execution = execution.markRunning().markSucceeded(output);
        TestIo.input("output", output);
        TestIo.output("status", execution.getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, execution.getStatus());
        assertEquals(200, execution.getOutput().get("statusCode"));
        assertNotNull(execution.getStartedAt());
        assertNotNull(execution.getFinishedAt());
        assertTrue(WorkflowNodeExecutionStatus.SUCCEEDED.isTerminal());
    }

    @Test
    void shouldGuaranteeImmutableConstructorDefaults() {
        WorkflowNodeExecution execution = new WorkflowNodeExecution("A", "节点A", "STATIC_TASK", null,
                WorkflowNodeExecutionStatus.PENDING, null, null, null, null, null);
        TestIo.input("nullInputs", true);
        TestIo.output("attempts", execution.getAttempts());
        assertEquals(0, execution.getAttempts());
        assertTrue(execution.getNodeConfig().isEmpty());
        assertTrue(execution.getOutput().isEmpty());
    }
}