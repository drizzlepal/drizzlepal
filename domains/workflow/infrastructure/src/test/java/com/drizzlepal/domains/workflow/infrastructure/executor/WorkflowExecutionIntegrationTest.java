package com.drizzlepal.domains.workflow.infrastructure.executor;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.workflow.application.command.ApproveWorkflowNodeCommand;
import com.drizzlepal.domains.workflow.application.command.RunWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.result.WorkflowInstanceResult;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowDefinition;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowDefinitionId;
import com.drizzlepal.domains.workflow.domain.port.WorkflowInstanceRepository;
import com.drizzlepal.domains.workflow.domain.repository.WorkflowDefinitionRepository;
import com.drizzlepal.domains.workflow.application.service.WorkflowExecutionService;
import com.drizzlepal.domains.workflow.infrastructure.AbstractWorkflowIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 工作流端到端集成测试：定义发布 → run 触发 → MANUAL 阻塞 → 审批驱动续跑 → 终态落库。
 */
class WorkflowExecutionIntegrationTest extends AbstractWorkflowIntegrationTest {

    @Autowired
    private WorkflowDefinitionRepository definitionRepository;

    @Autowired
    private WorkflowInstanceRepository instanceRepository;

    @Autowired
    private WorkflowExecutionService executionService;

    private WorkflowNodeSpec agent(String key, String prompt) {
        return new WorkflowNodeSpec(key, key, WorkflowNodeType.AGENT_ISLAND, Map.of("goal", prompt));
    }

    private String publishDefinition(String id, String code, WorkflowGraph graph) {
        definitionRepository.save(new WorkflowDefinition(new WorkflowDefinitionId(id), code, code, null,
                WorkflowDefinitionStatus.ENABLED, graph));
        return id;
    }

    private WorkflowInstance await(Predicate<WorkflowInstance> predicate, String instanceId) {
        long deadline = System.currentTimeMillis() + 15000;
        WorkflowInstance instance;
        while (true) {
            instance = instanceRepository.findById(instanceId).orElseThrow();
            if (predicate.test(instance)) {
                return instance;
            }
            if (System.currentTimeMillis() > deadline) {
                String detail = instance.getNodeExecutions().values().stream()
                        .map(n -> n.getNodeKey() + "=" + n.getStatus() + "/" + n.getError() + "/" + n.getOutput())
                        .reduce("", (a, b) -> a + " | " + b);
                fail("等待实例状态超时: " + instanceId + " status=" + instance.getStatus() + " version=" + instance.getVersion()
                        + detail);
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
    }

    @Test
    void shouldRunApproveAndReachTerminalState() {
        String defId = "wf-e2e-approve";
        publishDefinition(defId, "refund-approve-e2e", new WorkflowGraph(
                List.of(agent("APPLY", "提交退款"), new WorkflowNodeSpec("REVIEW", "审批", WorkflowNodeType.MANUAL, Map.of()),
                        agent("DONE", "退款完成")),
                List.of(new WorkflowEdgeSpec("APPLY", "REVIEW", null), new WorkflowEdgeSpec("REVIEW", "DONE", null))));

        var runResult = executionService
                .run(new RunWorkflowDefinitionCommand(defId, WorkflowTriggerSource.MANUAL, "u-1"));
        TestIo.input("definitionId", defId);
        TestIo.output("runStatus", runResult.getStatus());
        assertEquals(WorkflowInstanceStatus.RUNNING, runResult.getStatus());

        await(i -> i.getStatus() == WorkflowInstanceStatus.BLOCKED, runResult.getInstanceId());

        WorkflowInstanceResult approved = executionService.approve(new ApproveWorkflowNodeCommand(
                runResult.getInstanceId(), "REVIEW", true, "同意", Map.of("extra", "ok"), "u-1"));
        assertEquals(true, approved.getNodes().stream().filter(n -> n.getNodeKey().equals("REVIEW")).findFirst().get()
                .getOutput().get("approve"));

        WorkflowInstance done = await(i -> i.getStatus() == WorkflowInstanceStatus.SUCCEEDED,
                runResult.getInstanceId());
        TestIo.output("finalStatus", done.getStatus());
        TestIo.output("apply", done.getNodeExecution("APPLY").getStatus());
        TestIo.output("review", done.getNodeExecution("REVIEW").getStatus());
        TestIo.output("done", done.getNodeExecution("DONE").getStatus());
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, done.getStatus());
        assertFalse(done.getNodeExecution("DONE").getOutput().isEmpty());
    }

    @Test
    void shouldTerminateWhenApprovalRejected() {
        String defId = "wf-e2e-reject";
        publishDefinition(defId, "refund-reject-e2e",
                new WorkflowGraph(
                        List.of(agent("APPLY", "提交退款"),
                                new WorkflowNodeSpec("REVIEW", "审批", WorkflowNodeType.MANUAL, Map.of())),
                        List.of(new WorkflowEdgeSpec("APPLY", "REVIEW", null))));

        var runResult = executionService
                .run(new RunWorkflowDefinitionCommand(defId, WorkflowTriggerSource.MANUAL, "u-1"));
        await(i -> i.getStatus() == WorkflowInstanceStatus.BLOCKED, runResult.getInstanceId());
        TestIo.input("approve", false);

        WorkflowInstanceResult rejected = executionService.approve(
                new ApproveWorkflowNodeCommand(runResult.getInstanceId(), "REVIEW", false, "不符合规则", Map.of(), "u-1"));
        TestIo.output("status", rejected.getStatus());
        TestIo.output("approveValue", rejected.getNodes().stream().filter(n -> n.getNodeKey().equals("REVIEW"))
                .findFirst().get().getOutput().get("approve"));
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, rejected.getStatus());
        assertEquals(false, rejected.getNodes().stream().filter(n -> n.getNodeKey().equals("REVIEW")).findFirst().get()
                .getOutput().get("approve"));

        WorkflowInstance persisted = instanceRepository.findById(runResult.getInstanceId()).orElseThrow();
        TestIo.output("persistedStatus", persisted.getStatus());
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, persisted.getStatus());
        assertEquals("不符合规则", persisted.getNodeExecution("REVIEW").getOutput().get("comment"));
    }
}