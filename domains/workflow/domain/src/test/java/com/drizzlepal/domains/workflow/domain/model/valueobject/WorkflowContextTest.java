package com.drizzlepal.domains.workflow.domain.model.valueobject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 四层执行上下文（input/variables/steps/system）值对象与实例投影测试。
 */
class WorkflowContextTest {

    private WorkflowInstance instance(Map<String, Object> input) {
        WorkflowGraph graph = new WorkflowGraph(
                List.of(new WorkflowNodeSpec("START", "开始", WorkflowNodeType.STATIC_TASK, Map.of("prompt", "开始"))),
                List.of());
        return WorkflowInstance.create("wf-ctx", "ctx", "上下文流程", WorkflowTriggerSource.MANUAL, "u-1", graph, input);
    }

    @Test
    void shouldProjectInstanceIntoFourLayers() {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("userId", "U-42");
        WorkflowInstance aggregate = instance(input);
        aggregate.startNodeExecution("START");
        aggregate.completeNodeExecution("START", Map.of("orderId", "NO-1"));

        WorkflowContext context = aggregate.buildContext();
        TestIo.input("instanceId", aggregate.getId());
        TestIo.output("inputLayer", context.getInput());
        TestIo.output("stepsLayer", context.getSteps());
        TestIo.output("systemStatus", context.getSystem().get("status"));

        assertEquals("U-42", context.getInput().get("userId"));
        assertEquals("NO-1", context.stepOutput("START", "orderId"));
        assertEquals("wf-ctx", context.getSystem().get("definitionId"));
        assertEquals("RUNNING", context.getSystem().get("status"));
    }

    @Test
    void shouldExposeFourKeyRootForSpel() {
        WorkflowContext context = instance(Map.of()).buildContext();
        Map<String, Object> root = context.root();
        TestIo.input("expectedKeys", 4);
        TestIo.output("rootKeys", root.keySet());
        assertTrue(root.containsKey("input"));
        assertTrue(root.containsKey("variables"));
        assertTrue(root.containsKey("steps"));
        assertTrue(root.containsKey("system"));
    }

    @Test
    void shouldWriteAndReadVariables() {
        WorkflowContext context = instance(Map.of()).buildContext();
        context.setVariable("orderId", "ORD-9");
        TestIo.input("variable", "orderId");
        TestIo.output("value", context.getVariable("orderId"));
        assertEquals("ORD-9", context.getVariable("orderId"));
    }

    @Test
    void shouldExposeStepStatusAndOutput() {
        WorkflowInstance aggregate = instance(Map.of());
        aggregate.startNodeExecution("START");
        aggregate.completeNodeExecution("START", Map.of("result", "ok"));
        WorkflowContext context = aggregate.buildContext();
        Map<String, Object> step = context.getSteps().get("START");
        TestIo.input("nodeKey", "START");
        TestIo.output("step", step);
        assertEquals("SUCCEEDED", step.get("status"));
        assertEquals("ok", context.stepOutput("START", "result"));
    }

    @Test
    void shouldRecordAndReadEvents() {
        WorkflowEvent event = WorkflowEvent
                .of(com.drizzlepal.domains.workflow.domain.model.enums.WorkflowEventType.NODE_STARTED, "START", "u-1");
        TestIo.input("eventType", event.getType());
        TestIo.output("nodeKey", event.getNodeKey());
        TestIo.output("occurredAtPresent", event.getOccurredAt() != null);
        assertEquals("START", event.getNodeKey());
        assertEquals("u-1", event.getOperatorId());
        assertNotNull(event.getOccurredAt());
    }

    @Test
    void shouldRecordEventIntoInstanceHistory() {
        WorkflowInstance aggregate = instance(Map.of());
        aggregate.recordEvent(
                WorkflowEvent.of(com.drizzlepal.domains.workflow.domain.model.enums.WorkflowEventType.INSTANCE_STARTED,
                        null, "u-1", Map.of("code", "ctx")));
        TestIo.input("recorded", 1);
        TestIo.output("eventCount", aggregate.getEvents().size());
        assertEquals(1, aggregate.getEvents().size());
        assertEquals("INSTANCE_STARTED", aggregate.getEvents().get(0).getType().name());
    }

    @Test
    void shouldRenderEmptyContextForFreshInstance() {
        WorkflowContext context = WorkflowContext.empty();
        TestIo.input("empty", true);
        TestIo.output("rootKeys", context.root().keySet());
        assertEquals(4, context.root().size());
        assertTrue(context.getVariables().isEmpty());
    }

    @Test
    void shouldCarryEdgeConditionIntoOutgoingEdges() {
        WorkflowGraph graph = new WorkflowGraph(
                List.of(new WorkflowNodeSpec("A", "A", WorkflowNodeType.STATIC_TASK, Map.of("prompt", "a")),
                        new WorkflowNodeSpec("B", "B", WorkflowNodeType.STATIC_TASK, Map.of("prompt", "b"))),
                List.of(new WorkflowEdgeSpec("A", "B", "steps.A.output.x == 1")));
        WorkflowInstance aggregate = WorkflowInstance.create("wf-ctx", "ctx", "ctx", WorkflowTriggerSource.MANUAL,
                "u-1", graph, Map.of());
        TestIo.input("from", "A");
        TestIo.output("condition", aggregate.getOutgoingEdges("A").get(0).getCondition());
        assertEquals("steps.A.output.x == 1", aggregate.getOutgoingEdges("A").get(0).getCondition());
    }
}
