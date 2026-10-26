package com.drizzlepal.domains.workflow.infrastructure.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.workflow.application.command.ApproveWorkflowNodeCommand;
import com.drizzlepal.domains.workflow.application.command.CancelWorkflowInstanceCommand;
import com.drizzlepal.domains.workflow.application.command.RunWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.WorkflowInstancePageQuery;
import com.drizzlepal.domains.workflow.application.result.WorkflowInstanceResult;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowDefinitionNotEnabledException;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowDefinitionNotFoundException;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowInstanceNotFoundException;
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
import com.drizzlepal.domains.workflow.infrastructure.run.WorkflowExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 工作流执行应用服务单元测试（Mock 仓储与执行器）。
 */
class WorkflowExecutionServiceImplTest {

    private WorkflowDefinitionRepository definitionRepository;
    private WorkflowInstanceRepository instanceRepository;
    private WorkflowExecutor executor;
    private WorkflowExecutionServiceImpl service;

    private static final String INSTANCE_ID = "inst-1";
    private static final String DEFINITION_ID = "wf-1";

    @BeforeEach
    void setUp() {
        definitionRepository = mock(WorkflowDefinitionRepository.class);
        instanceRepository = mock(WorkflowInstanceRepository.class);
        executor = mock(WorkflowExecutor.class);
        when(instanceRepository.save(any(WorkflowInstance.class))).thenAnswer(inv -> {
            WorkflowInstance inst = inv.getArgument(0);
            if (inst.getId() == null) {
                inst.setId("gen-" + System.nanoTime());
            }
            return inst;
        });
        service = new WorkflowExecutionServiceImpl(definitionRepository, instanceRepository, executor);
    }

    private WorkflowGraph linearGraph() {
        return new WorkflowGraph(
                List.of(new WorkflowNodeSpec("APPLY", "申请", WorkflowNodeType.AGENT_ISLAND, Map.of()),
                        new WorkflowNodeSpec("APPROVAL", "审批", WorkflowNodeType.MANUAL, Map.of())),
                List.of(new WorkflowEdgeSpec("APPLY", "APPROVAL", null)));
    }

    private WorkflowDefinition enabledDefinition() {
        return new WorkflowDefinition(new WorkflowDefinitionId(DEFINITION_ID), "refund", "退款流程", null,
                WorkflowDefinitionStatus.ENABLED, linearGraph());
    }

    private WorkflowInstance runningInstance() {
        return WorkflowInstance.create(DEFINITION_ID, "refund", "退款流程", WorkflowTriggerSource.MANUAL, "u-1",
                linearGraph());
    }

    @Test
    void shouldReturnInstanceWhenQueried() {
        WorkflowInstance instance = runningInstance();
        instance.setId(INSTANCE_ID);
        when(instanceRepository.findById(INSTANCE_ID)).thenReturn(Optional.of(instance));
        TestIo.input("instanceId", INSTANCE_ID);
        WorkflowInstanceResult result = service.getInstance(INSTANCE_ID);
        assertEquals(WorkflowInstanceStatus.RUNNING, result.getStatus());
        TestIo.output("status", result.getStatus());
        assertEquals(INSTANCE_ID, result.getId());
        verify(instanceRepository).findById(INSTANCE_ID);
    }

    @Test
    void shouldThrowWhenInstanceMissing() {
        when(instanceRepository.findById(anyString())).thenReturn(Optional.empty());
        TestIo.input("instanceId", "ghost");
        assertThrows(WorkflowInstanceNotFoundException.class, () -> service.getInstance("ghost"));
        TestIo.output("throwType", WorkflowInstanceNotFoundException.class.getSimpleName());
    }

    @Test
    void shouldRunEnabledDefinition() {
        when(definitionRepository.findById(any(WorkflowDefinitionId.class)))
                .thenReturn(Optional.of(enabledDefinition()));
        TestIo.input("definitionId", DEFINITION_ID);
        TestIo.input("trigger", WorkflowTriggerSource.MANUAL);
        var result = service.run(new RunWorkflowDefinitionCommand(DEFINITION_ID, WorkflowTriggerSource.MANUAL, "u-1"));
        TestIo.output("instanceStatus", result.getStatus());
        TestIo.output("instanceId", result.getInstanceId());
        assertEquals(WorkflowInstanceStatus.RUNNING, result.getStatus());
        assertNotNull(result.getInstanceId());
        verify(instanceRepository, atLeastOnce()).save(any(WorkflowInstance.class));
    }

    @Test
    void shouldRejectNonEnabledDefinition() {
        when(definitionRepository.findById(any(WorkflowDefinitionId.class)))
                .thenReturn(Optional.of(new WorkflowDefinition(new WorkflowDefinitionId(DEFINITION_ID), "refund",
                        "退款流程", null, WorkflowDefinitionStatus.DRAFT, linearGraph())));
        TestIo.input("status", WorkflowDefinitionStatus.DRAFT);
        assertThrows(WorkflowDefinitionNotEnabledException.class, () -> service
                .run(new RunWorkflowDefinitionCommand(DEFINITION_ID, WorkflowTriggerSource.MANUAL, "u-1")));
        TestIo.output("rejected", true);
    }

    @Test
    void shouldThrowWhenDefinitionMissing() {
        when(definitionRepository.findById(any(WorkflowDefinitionId.class))).thenReturn(Optional.empty());
        TestIo.input("definitionId", "ghost");
        assertThrows(WorkflowDefinitionNotFoundException.class,
                () -> service.run(new RunWorkflowDefinitionCommand("ghost", WorkflowTriggerSource.MANUAL, "u-1")));
        TestIo.output("throwType", WorkflowDefinitionNotFoundException.class.getSimpleName());
    }

    @Test
    void shouldApplyRejectWithoutTriggeringNext() {
        WorkflowInstance instance = runningInstance();
        instance.setId(INSTANCE_ID);
        instance.startNodeExecution("APPLY");
        instance.completeNodeExecution("APPLY", Map.of("amount", 100));
        instance.blockNodeExecution("APPROVAL");
        when(instanceRepository.findById(INSTANCE_ID)).thenReturn(Optional.of(instance));
        TestIo.input("approve", false);
        TestIo.input("comment", "金额异常");
        WorkflowInstanceResult result = service
                .approve(new ApproveWorkflowNodeCommand(INSTANCE_ID, "APPROVAL", false, "金额异常", Map.of(), "u-1"));
        TestIo.output("status", result.getStatus());
        TestIo.output("approveValue", result.getNodes().stream().filter(n -> n.getNodeKey().equals("APPROVAL"))
                .findFirst().get().getOutput().get("approve"));
        assertEquals(false, result.getNodes().stream().filter(n -> n.getNodeKey().equals("APPROVAL")).findFirst().get()
                .getOutput().get("approve"));
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, result.getStatus());
        verify(executor, never()).execute(any());
    }

    @Test
    void shouldCancelRunningInstance() {
        WorkflowInstance instance = runningInstance();
        instance.setId(INSTANCE_ID);
        when(instanceRepository.findById(INSTANCE_ID)).thenReturn(Optional.of(instance));
        TestIo.input("instanceId", INSTANCE_ID);
        WorkflowInstanceResult result = service.cancel(new CancelWorkflowInstanceCommand(INSTANCE_ID, "u-1"));
        TestIo.output("status", result.getStatus());
        assertEquals(WorkflowInstanceStatus.CANCELLED, result.getStatus());
        verify(instanceRepository).save(instance);
        verify(executor, never()).execute(any());
    }

    @Test
    void shouldResumeNonTerminalInstance() {
        WorkflowInstance instance = runningInstance();
        instance.setId(INSTANCE_ID);
        when(instanceRepository.findById(INSTANCE_ID)).thenReturn(Optional.of(instance));
        TestIo.input("instanceId", INSTANCE_ID);
        TestIo.input("terminal", false);
        WorkflowInstanceResult result = service.resume(INSTANCE_ID);
        TestIo.output("status", result.getStatus());
        assertEquals(WorkflowInstanceStatus.RUNNING, result.getStatus());
        verify(executor).execute(same(instance));
        verify(instanceRepository).save(same(instance));
    }

    @Test
    void shouldSkipExecutorForTerminalResume() {
        WorkflowInstance instance = runningInstance();
        instance.setId(INSTANCE_ID);
        instance.cancel();
        when(instanceRepository.findById(INSTANCE_ID)).thenReturn(Optional.of(instance));
        TestIo.input("instanceId", INSTANCE_ID);
        TestIo.input("terminal", true);
        WorkflowInstanceResult result = service.resume(INSTANCE_ID);
        TestIo.output("status", result.getStatus());
        assertEquals(WorkflowInstanceStatus.CANCELLED, result.getStatus());
        verify(executor, never()).execute(any());
    }

    @Test
    void shouldPageInstances() {
        WorkflowInstance instance = runningInstance();
        instance.setId(INSTANCE_ID);
        when(instanceRepository.page(any(), eq(null), eq("u-1"), eq(WorkflowInstanceStatus.RUNNING)))
                .thenReturn(new PageResult<>(List.of(instance), 1, 1, 10));
        WorkflowInstancePageQuery query = new WorkflowInstancePageQuery();
        query.setOperatorId("u-1");
        query.setStatus(WorkflowInstanceStatus.RUNNING);
        TestIo.input("operatorId", "u-1");
        TestIo.input("status", WorkflowInstanceStatus.RUNNING);
        PageResult<WorkflowInstanceResult> page = service.pageInstances(query);
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals(INSTANCE_ID, page.getRecords().get(0).getId());
    }
}