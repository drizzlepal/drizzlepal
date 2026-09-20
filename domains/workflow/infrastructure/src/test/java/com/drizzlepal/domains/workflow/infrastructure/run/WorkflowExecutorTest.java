package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionPort;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionRequest;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionResult;
import com.drizzlepal.domains.workflow.domain.port.AgentStreamEvent;
import com.drizzlepal.domains.workflow.domain.port.AgentStreamListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 工作流执行器编排能力单元测试（条件路由 / 分支 / 重试 / 超时 / 模板 / MANUAL 阻塞 / 幂等恢复）。
 */
class WorkflowExecutorTest {

    private AgentExecutionPort agentPort;
    private WorkflowHttpInvoker httpInvoker;
    private WorkflowExecutor executor;

    @BeforeEach
    void setUp() {
        agentPort = mock(AgentExecutionPort.class);
        httpInvoker = mock(WorkflowHttpInvoker.class);
        executor = new WorkflowExecutor(agentPort, new SpelWorkflowExpressionEvaluator(), httpInvoker);
    }

    @AfterEach
    void tearDown() {
        executor.shutdown();
    }

    private WorkflowInstance instance(WorkflowGraph graph) {
        return WorkflowInstance.create("wf-1", "demo", "演示流程", WorkflowTriggerSource.MANUAL, "u-1", graph);
    }

    @Test
    void shouldRunSingleAgentNode() {
        when(agentPort.execute(any(AgentExecutionRequest.class)))
                .thenReturn(new AgentExecutionResult("分析完成", Map.of("model", "gpt-5")));
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("ANALYZE", "分析", WorkflowNodeType.AGENT, Map.of("prompt", "请分析"))),
                List.of()));
        TestIo.input("nodeType", WorkflowNodeType.AGENT);
        executor.execute(instance);
        TestIo.output("nodeStatus", instance.getNodeExecution("ANALYZE").getStatus());
        TestIo.output("instanceStatus", instance.getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("ANALYZE").getStatus());
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, instance.getStatus());
        assertEquals("分析完成", instance.getNodeExecution("ANALYZE").getOutput().get("result"));
        verify(agentPort).execute(any(AgentExecutionRequest.class));
    }

    @Test
    void shouldCollectStreamOutput() {
        when(agentPort.execute(any(AgentExecutionRequest.class))).thenThrow(new IllegalStateException("不应走单次模式"));
        doAnswer(inv -> {
            AgentStreamListener listener = inv.getArgument(1);
            listener.onChunk(new AgentStreamEvent("这是流式占位输出", false));
            listener.onComplete(new AgentExecutionResult("这是流式占位输出（提示词长度 4）", Map.of("placeholder", true)));
            return null;
        }).when(agentPort).executeStream(any(AgentExecutionRequest.class), any(AgentStreamListener.class));
        WorkflowInstance instance = instance(new WorkflowGraph(List.of(
                new WorkflowNodeSpec("STREAM", "流式", WorkflowNodeType.AGENT, Map.of("prompt", "流式输出", "stream", true))),
                List.of()));
        TestIo.input("stream", true);
        executor.execute(instance);
        TestIo.output("nodeStatus", instance.getNodeExecution("STREAM").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("STREAM").getStatus());
        String result = (String) instance.getNodeExecution("STREAM").getOutput().get("result");
        TestIo.output("result", result);
        assertTrue(result.contains("这是流式占位输出"));
        verify(agentPort, never()).execute(any());
    }

    @Test
    void shouldInvokeHttpNodeWithRenderedUrl() {
        when(agentPort.execute(any(AgentExecutionRequest.class)))
                .thenReturn(new AgentExecutionResult("下单成功", Map.of("orderId", "NO-1")));
        when(httpInvoker.invoke(any(String.class), any(String.class), any(), any()))
                .thenReturn(new WorkflowHttpInvoker.HttpInvokeResult(200, "{\"ok\":true}",
                        Map.of("Content-Type", "application/json")));
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("CREATE", "下单", WorkflowNodeType.AGENT, Map.of("prompt", "下单")),
                        new WorkflowNodeSpec("CALLBACK", "回调", WorkflowNodeType.HTTP,
                                Map.of("method", "POST", "url", "http://callback.com/#{steps.CREATE.output.orderId}",
                                        "headers", Map.of("A", "B"), "body",
                                        Map.of("orderId", "#{steps.CREATE.output.orderId}")))),
                List.of(new WorkflowEdgeSpec("CREATE", "CALLBACK", null))));
        TestIo.input("url", "http://callback.com/#{steps.CREATE.output.orderId}");
        executor.execute(instance);
        TestIo.output("callbacks", instance.getNodeExecution("CALLBACK").getOutput());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("CALLBACK").getStatus());
        assertEquals(200, instance.getNodeExecution("CALLBACK").getOutput().get("statusCode"));
        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        verify(httpInvoker).invoke(eq("POST"), urlCaptor.capture(), any(), any());
        assertEquals("http://callback.com/NO-1", urlCaptor.getValue());
    }

    @Test
    void shouldBlockAtManualNode() {
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("APPLY", "申请", WorkflowNodeType.AGENT, Map.of("prompt", "申请")),
                        new WorkflowNodeSpec("APPROVAL", "审批", WorkflowNodeType.MANUAL, Map.of())),
                List.of(new WorkflowEdgeSpec("APPLY", "APPROVAL", null))));
        when(agentPort.execute(any(AgentExecutionRequest.class))).thenReturn(new AgentExecutionResult("已提交", Map.of()));
        TestIo.input("manual", true);
        executor.execute(instance);
        TestIo.output("manualStatus", instance.getNodeExecution("APPROVAL").getStatus());
        TestIo.output("instanceStatus", instance.getStatus());
        assertEquals(WorkflowNodeExecutionStatus.BLOCKED, instance.getNodeExecution("APPROVAL").getStatus());
        assertEquals(WorkflowInstanceStatus.BLOCKED, instance.getStatus());
    }

    @Test
    void shouldDelayNodeSleepConfiguredSeconds() {
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("WAIT", "等待", WorkflowNodeType.DELAY, Map.of("seconds", 0))), List.of()));
        TestIo.input("seconds", 0);
        executor.execute(instance);
        TestIo.output("nodeStatus", instance.getNodeExecution("WAIT").getStatus());
        TestIo.output("sleepSeconds", instance.getNodeExecution("WAIT").getOutput().get("sleepSeconds"));
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("WAIT").getStatus());
        assertEquals(0.0, instance.getNodeExecution("WAIT").getOutput().get("sleepSeconds"));
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, instance.getStatus());
    }

    @Test
    void shouldRouteConditionallyLikeLlmRouter() {
        when(agentPort.execute(any(AgentExecutionRequest.class)))
                .thenReturn(new AgentExecutionResult("已分类", Map.of("choice", "SEARCH")));
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("CLASSIFY", "分类", WorkflowNodeType.AGENT, Map.of("prompt", "分类")),
                        new WorkflowNodeSpec("SEARCH", "搜索", WorkflowNodeType.AGENT, Map.of("prompt", "搜索")),
                        new WorkflowNodeSpec("ANSWER", "问答", WorkflowNodeType.AGENT, Map.of("prompt", "回答"))),
                List.of(new WorkflowEdgeSpec("CLASSIFY", "SEARCH", "steps.CLASSIFY.output.choice == 'SEARCH'"),
                        new WorkflowEdgeSpec("CLASSIFY", "ANSWER", "steps.CLASSIFY.output.choice == 'ANSWER'"))));
        TestIo.input("choice", "SEARCH");
        executor.execute(instance);
        TestIo.output("searchStatus", instance.getNodeExecution("SEARCH").getStatus());
        TestIo.output("answerStatus", instance.getNodeExecution("ANSWER").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("SEARCH").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.PENDING, instance.getNodeExecution("ANSWER").getStatus());
        assertEquals(WorkflowInstanceStatus.RUNNING, instance.getStatus());
        verify(agentPort, times(2)).execute(any(AgentExecutionRequest.class));
    }

    @Test
    void shouldFanOutToUnconditionalParallelBranches() {
        when(agentPort.execute(any(AgentExecutionRequest.class))).thenReturn(new AgentExecutionResult("ok", Map.of()));
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("ROOT", "根", WorkflowNodeType.AGENT, Map.of("prompt", "root")),
                        new WorkflowNodeSpec("B1", "分支1", WorkflowNodeType.AGENT, Map.of("prompt", "b1")),
                        new WorkflowNodeSpec("B2", "分支2", WorkflowNodeType.AGENT, Map.of("prompt", "b2"))),
                List.of(new WorkflowEdgeSpec("ROOT", "B1", null), new WorkflowEdgeSpec("ROOT", "B2", null))));
        TestIo.input("branches", 2);
        executor.execute(instance);
        TestIo.output("b1", instance.getNodeExecution("B1").getStatus());
        TestIo.output("b2", instance.getNodeExecution("B2").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("B1").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("B2").getStatus());
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, instance.getStatus());
    }

    @Test
    void shouldRetryThenSucceed() {
        when(agentPort.execute(any(AgentExecutionRequest.class))).thenThrow(new IllegalStateException("LLM 熔断"))
                .thenReturn(new AgentExecutionResult("终于成功", Map.of()));
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("TASK", "任务", WorkflowNodeType.AGENT, Map.of("prompt", "任务", "retry", 1))),
                List.of()));
        TestIo.input("retry", 1);
        executor.execute(instance);
        TestIo.output("attempts", instance.getNodeExecution("TASK").getAttempts());
        TestIo.output("nodeStatus", instance.getNodeExecution("TASK").getStatus());
        assertEquals(2, instance.getNodeExecution("TASK").getAttempts());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("TASK").getStatus());
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, instance.getStatus());
        verify(agentPort, times(2)).execute(any(AgentExecutionRequest.class));
    }

    @Test
    void shouldFailWhenRetryExhausted() {
        when(agentPort.execute(any(AgentExecutionRequest.class))).thenThrow(new IllegalStateException("持续失败"));
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("TASK", "任务", WorkflowNodeType.AGENT, Map.of("prompt", "任务", "retry", 1))),
                List.of()));
        TestIo.input("retry", 1);
        TestIo.input("alwaysFail", true);
        executor.execute(instance);
        TestIo.output("attempts", instance.getNodeExecution("TASK").getAttempts());
        TestIo.output("nodeStatus", instance.getNodeExecution("TASK").getStatus());
        assertEquals(2, instance.getNodeExecution("TASK").getAttempts());
        assertEquals(WorkflowNodeExecutionStatus.FAILED, instance.getNodeExecution("TASK").getStatus());
        assertEquals(WorkflowInstanceStatus.FAILED, instance.getStatus());
        verify(agentPort, times(2)).execute(any(AgentExecutionRequest.class));
    }

    @Test
    void shouldMarkNodeFailedOnTimeout() {
        when(agentPort.execute(any(AgentExecutionRequest.class))).thenAnswer(inv -> {
            Thread.sleep(3000);
            return new AgentExecutionResult("太慢", Map.of());
        });
        WorkflowInstance instance = instance(new WorkflowGraph(List.of(new WorkflowNodeSpec("SLOW", "慢节点",
                WorkflowNodeType.AGENT, Map.of("prompt", "慢", "timeoutSeconds", 1))), List.of()));
        TestIo.input("timeoutSeconds", 1);
        long started = System.currentTimeMillis();
        executor.execute(instance);
        TestIo.output("costMs", System.currentTimeMillis() - started);
        TestIo.output("nodeStatus", instance.getNodeExecution("SLOW").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.FAILED, instance.getNodeExecution("SLOW").getStatus());
        assertEquals(WorkflowInstanceStatus.FAILED, instance.getStatus());
        assertTrue(instance.getNodeExecution("SLOW").getError().contains("超时"));
    }

    @Test
    void shouldRenderContextTemplateIntoAgentPrompt() {
        when(agentPort.execute(any(AgentExecutionRequest.class)))
                .thenReturn(new AgentExecutionResult("已下单", Map.of("orderId", "NO-9")));
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("CREATE", "下单", WorkflowNodeType.AGENT, Map.of("prompt", "创建订单并返回订单号")),
                        new WorkflowNodeSpec("NOTIFY", "通知", WorkflowNodeType.AGENT,
                                Map.of("prompt", "通知客户订单 #{steps.CREATE.output.orderId} 已创建"))),
                List.of(new WorkflowEdgeSpec("CREATE", "NOTIFY", null))));
        TestIo.input("promptTemplate", "通知客户订单 #{steps.CREATE.output.orderId} 已创建");
        executor.execute(instance);
        TestIo.output("notifyOutput", instance.getNodeExecution("NOTIFY").getOutput());
        ArgumentCaptor<AgentExecutionRequest> captor = ArgumentCaptor.forClass(AgentExecutionRequest.class);
        verify(agentPort, times(2)).execute(captor.capture());
        assertEquals("通知客户订单 NO-9 已创建", captor.getAllValues().get(1).getPrompt());
    }

    @Test
    void shouldBeIdempotentAcrossExecutions() {
        when(agentPort.execute(any(AgentExecutionRequest.class))).thenReturn(new AgentExecutionResult("完成", Map.of()));
        WorkflowInstance instance = instance(new WorkflowGraph(
                List.of(new WorkflowNodeSpec("A", "A", WorkflowNodeType.AGENT, Map.of("prompt", "a")),
                        new WorkflowNodeSpec("B", "B", WorkflowNodeType.AGENT, Map.of("prompt", "b"))),
                List.of(new WorkflowEdgeSpec("A", "B", null))));
        executor.execute(instance);
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, instance.getStatus());
        executor.execute(instance);
        TestIo.input("executions", 2);
        TestIo.output("instanceStatus", instance.getStatus());
        TestIo.output("aStatus", instance.getNodeExecution("A").getStatus());
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, instance.getStatus());
        verify(agentPort, times(2)).execute(any(AgentExecutionRequest.class));
    }

    @Test
    void shouldApplyOutputAndInputMappings() {
        when(agentPort.execute(any(AgentExecutionRequest.class)))
                .thenReturn(new AgentExecutionResult("ok", Map.of("targetUrl", "http://callback.com/NO-1")));
        when(httpInvoker.invoke(any(String.class), any(String.class), any(), any()))
                .thenReturn(new WorkflowHttpInvoker.HttpInvokeResult(200, "{}", Map.of()));
        WorkflowInstance instance = instance(
                new WorkflowGraph(
                        List.of(new WorkflowNodeSpec("A", "A", WorkflowNodeType.AGENT, Map.of("prompt", "a"), Map.of(),
                                Map.of("variables.targetUrl", "#{steps.A.output.targetUrl}")),
                                new WorkflowNodeSpec("B", "B", WorkflowNodeType.HTTP,
                                        Map.of("method", "POST", "url", "http://placeholder"),
                                        Map.of("url", "#{variables.targetUrl}"), Map.of())),
                        List.of(new WorkflowEdgeSpec("A", "B", null))));
        TestIo.input("outputMapping", "variables.targetUrl");
        TestIo.input("inputMapping", "url <- #{variables.targetUrl}");
        executor.execute(instance);
        TestIo.output("variables", instance.getVariables());
        assertEquals("http://callback.com/NO-1", instance.getVariables().get("targetUrl"));
        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        verify(httpInvoker).invoke(eq("POST"), urlCaptor.capture(), any(), any());
        TestIo.output("resolvedUrl", urlCaptor.getValue());
        assertEquals("http://callback.com/NO-1", urlCaptor.getValue());
    }

    @Test
    void shouldResolveInputMappingFromInstanceInput() {
        when(agentPort.execute(any(AgentExecutionRequest.class))).thenReturn(new AgentExecutionResult("ok", Map.of()));
        WorkflowGraph graph = new WorkflowGraph(List.of(new WorkflowNodeSpec("A", "A", WorkflowNodeType.DELAY,
                Map.of("seconds", 0), Map.of("seconds", "#{input.seconds}"), Map.of())), List.of());
        WorkflowInstance instance = WorkflowInstance.create("wf-1", "demo", "演示流程", WorkflowTriggerSource.MANUAL, "u-1",
                graph, Map.of("seconds", 0));
        TestIo.input("input", instance.getInput());
        executor.execute(instance);
        TestIo.output("nodeStatus", instance.getNodeExecution("A").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("A").getStatus());
        assertFalse(instance.getEvents().isEmpty());
    }

    /**
     * 嵌套并发回归测试：多层扇出（ROOT → B1,B2 → C1,C2,C3,C4），验证 ForkJoinPool work-stealing
     * 不死锁。
     *
     * <p>
     * 结构：
     * 
     * <pre>
     * ROOT → B1 → C1
     *      → B2 → C2, C3
     * </pre>
     * 
     * ROOT 完成后 B1/B2 并行启动；B1 完成后 C1 启动；B2 完成后 C2/C3 并行启动。 使用 DELAY 节点（短延迟）验证
     * managedBlock 在嵌套并发下不阻塞线程池。
     * </p>
     */
    @Test
    void shouldHandleNestedConcurrentFanOutWithoutDeadlock() {
        // 所有节点都是 DELAY(0) — 不依赖外部服务，纯并发测试
        WorkflowGraph graph = new WorkflowGraph(
                List.of(new WorkflowNodeSpec("ROOT", "根", WorkflowNodeType.DELAY, Map.of("seconds", 0)),
                        new WorkflowNodeSpec("B1", "分支1", WorkflowNodeType.DELAY, Map.of("seconds", 0)),
                        new WorkflowNodeSpec("B2", "分支2", WorkflowNodeType.DELAY, Map.of("seconds", 0)),
                        new WorkflowNodeSpec("C1", "叶子1", WorkflowNodeType.DELAY, Map.of("seconds", 0)),
                        new WorkflowNodeSpec("C2", "叶子2", WorkflowNodeType.DELAY, Map.of("seconds", 0))),
                List.of(new WorkflowEdgeSpec("ROOT", "B1", null), new WorkflowEdgeSpec("ROOT", "B2", null),
                        new WorkflowEdgeSpec("B1", "C1", null), new WorkflowEdgeSpec("B2", "C2", null)));
        WorkflowInstance instance = instance(graph);

        TestIo.input("concurrentNodes", 5);
        executor.execute(instance);

        TestIo.output("rootStatus", instance.getNodeExecution("ROOT").getStatus());
        TestIo.output("b1Status", instance.getNodeExecution("B1").getStatus());
        TestIo.output("b2Status", instance.getNodeExecution("B2").getStatus());
        TestIo.output("c1Status", instance.getNodeExecution("C1").getStatus());
        TestIo.output("c2Status", instance.getNodeExecution("C2").getStatus());
        TestIo.output("instanceStatus", instance.getStatus());

        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("ROOT").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("B1").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("B2").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("C1").getStatus());
        assertEquals(WorkflowNodeExecutionStatus.SUCCEEDED, instance.getNodeExecution("C2").getStatus());
        assertEquals(WorkflowInstanceStatus.SUCCEEDED, instance.getStatus());
    }
}
