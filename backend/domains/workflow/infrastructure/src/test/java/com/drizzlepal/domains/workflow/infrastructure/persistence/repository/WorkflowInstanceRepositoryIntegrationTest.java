package com.drizzlepal.domains.workflow.infrastructure.persistence.repository;

import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowEventType;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowEvent;
import com.drizzlepal.domains.workflow.domain.port.WorkflowInstanceRepository;
import com.drizzlepal.domains.workflow.infrastructure.AbstractWorkflowIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 工作流实例仓储集成测试：图快照（含边条件与重试计数）与节点执行状态完整落库往返。
 */
class WorkflowInstanceRepositoryIntegrationTest extends AbstractWorkflowIntegrationTest {

    @Autowired
    private WorkflowInstanceRepository repository;

    private WorkflowInstance newInstance(String definitionId, String code) {
        WorkflowGraph graph = new WorkflowGraph(
                List.of(new WorkflowNodeSpec("APPLY", "申请", WorkflowNodeType.AGENT_ISLAND, Map.of("goal", "申请")),
                        new WorkflowNodeSpec("REVIEW", "审批", WorkflowNodeType.MANUAL, Map.of())),
                List.of(new WorkflowEdgeSpec("APPLY", "REVIEW", "steps.APPLY.output.amount < 1000")));
        return WorkflowInstance.create(definitionId, code, "退款流程", WorkflowTriggerSource.MANUAL, "u-1", graph);
    }

    @Test
    void shouldPersistGraphConditionAndNodeStates() {
        WorkflowInstance instance = newInstance("wf-def-1", "refund-persist");
        instance.startNodeExecution("APPLY");
        instance.completeNodeExecution("APPLY", Map.of("amount", 500));
        instance.startNodeExecution("REVIEW");
        instance.failNodeExecution("REVIEW", "boom");

        WorkflowInstance saved = repository.save(instance);
        TestIo.input("instanceId", saved.getId());

        WorkflowInstance reloaded = repository.findById(saved.getId()).orElseThrow();
        TestIo.output("edgeCondition", reloaded.getOutgoingEdges("APPLY").get(0).getCondition());
        TestIo.output("applyStatus", reloaded.getNodeExecution("APPLY").getStatus());
        TestIo.output("reviewStatus", reloaded.getNodeExecution("REVIEW").getStatus());
        TestIo.output("attempts", reloaded.getNodeExecution("REVIEW").getAttempts());

        assertEquals("steps.APPLY.output.amount < 1000", reloaded.getOutgoingEdges("APPLY").get(0).getCondition());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, reloaded.getNodeExecution("APPLY").getStatus());
        assertEquals(500, reloaded.getNodeExecution("APPLY").getOutput().get("amount"));
        assertEquals(WorkflowNodeExecutionStatus.FAILED, reloaded.getNodeExecution("REVIEW").getStatus());
        assertEquals("boom", reloaded.getNodeExecution("REVIEW").getError());
        assertEquals(1, reloaded.getNodeExecution("REVIEW").getAttempts());
        assertEquals(WorkflowTriggerSource.MANUAL, reloaded.getTriggerSource());
    }

    @Test
    void shouldPersistInputVariablesAndEvents() {
        WorkflowGraph graph = new WorkflowGraph(
                List.of(new WorkflowNodeSpec("APPLY", "申请", WorkflowNodeType.AGENT_ISLAND, Map.of("goal", "申请"))),
                List.of());
        WorkflowInstance instance = WorkflowInstance.create("wf-def-ctx", "refund-ctx", "退款流程",
                WorkflowTriggerSource.MANUAL, "u-1", graph, Map.of("userId", "U-7"));
        instance.setVariables(Map.of("orderId", "ORD-1"));
        instance.recordEvent(WorkflowEvent.of(WorkflowEventType.NODE_STARTED, "APPLY", "u-1"));
        instance.recordEvent(WorkflowEvent.of(WorkflowEventType.NODE_SUCCEEDED, "APPLY", "u-1",
                Map.of("output", Map.of("amount", 500))));

        WorkflowInstance saved = repository.save(instance);
        TestIo.input("instanceId", saved.getId());
        WorkflowInstance reloaded = repository.findById(saved.getId()).orElseThrow();
        TestIo.output("input", reloaded.getInput());
        TestIo.output("variables", reloaded.getVariables());
        TestIo.output("eventCount", reloaded.getEvents().size());

        assertEquals("U-7", reloaded.getInput().get("userId"));
        assertEquals("ORD-1", reloaded.getVariables().get("orderId"));
        assertEquals(2, reloaded.getEvents().size());
        assertEquals("NODE_STARTED", reloaded.getEvents().get(0).getType().name());
        assertEquals("APPLY", reloaded.getEvents().get(1).getNodeKey());
    }

    @Test
    void shouldPageInstancesByFilters() {
        WorkflowInstance active = newInstance("wf-def-page", "refund-page-active");
        repository.save(active);
        WorkflowInstance cancelled = newInstance("wf-def-page", "refund-page-cancelled");
        cancelled.cancel();
        repository.save(cancelled);

        Pageable pageable = new Pageable(1, 10);
        TestIo.input("codeKeyword", "refund-page");
        PageResult<WorkflowInstance> result = repository.page(pageable, "refund-page-cancelled", null, null);
        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
        WorkflowInstance byStatus = repository
                .page(pageable, "refund-page-active", null, WorkflowInstanceStatus.RUNNING).getRecords().get(0);
        TestIo.output("activeStatus", byStatus.getStatus());
        assertEquals(WorkflowInstanceStatus.RUNNING, byStatus.getStatus());
    }

    @Test
    void shouldFindOnlyActiveInstancesForDefinition() {
        WorkflowInstance active = newInstance("wf-def-fin", "refund-fin-active");
        repository.save(active);
        WorkflowInstance done = newInstance("wf-def-fin", "refund-fin-done");
        done.cancel();
        repository.save(done);

        List<WorkflowInstance> activeOnes = repository.findActiveByDefinitionId("wf-def-fin");
        TestIo.input("definitionId", "wf-def-fin");
        TestIo.output("activeCount", activeOnes.size());
        assertEquals(1, activeOnes.size());
        assertTrue(activeOnes.stream().noneMatch(i -> i.getStatus() == WorkflowInstanceStatus.CANCELLED));
    }
}