package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowEvent;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowEventType;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionPort;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionRequest;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionResult;
import com.drizzlepal.domains.workflow.domain.port.AgentStreamEvent;
import com.drizzlepal.domains.workflow.domain.port.AgentStreamListener;

import org.springframework.stereotype.Component;

/**
 * 工作流执行器（基础设施层实现）。
 *
 * <p>
 * 按有向无环图拓扑推进节点，支持四类节点：AGENT（Agent 执行端口，单次或流式）、HTTP、DELAY、MANUAL（人工审批）。
 * 每次调用入口幂等：仅推进当前可运行的 PENDING 节点，进程中断后再次调用即可从 Checkpoint 恢复。
 * </p>
 *
 * <p>
 * 编排能力：
 * <ul>
 * <li><b>条件路由/LLM Router</b>：边可携带条件表达式，对「节点 key →
 * 输出」上下文求值；无条件边恒命中，条件边按命中与否单走；</li>
 * <li><b>数据流</b>：节点配置中的 {@code #{...}} 模板片段使用上游输出实时渲染，输出按节点 key 汇入上下文；</li>
 * <li><b>重试</b>：节点配置 {@code retry} 指定失败重试次数，超出后节点 FAILED；</li>
 * <li><b>超时</b>：节点配置 {@code timeoutSeconds} 指定单次执行上限，超时按失败处理；</li>
 * <li><b>Checkpoint</b>：实例与节点执行状态持久化在库中，异常中断后由执行服务 {@code resume} 重新推进。</li>
 * </ul>
 * </p>
 */
@Component
public class WorkflowExecutor {

    private static final int MAX_RETRY_DELAY_MS = 200;

    private final ExecutorService nodeExecutor = Executors.newFixedThreadPool(8);

    private final AgentExecutionPort agentExecutionPort;

    private final WorkflowExpressionEvaluator expressionEvaluator;

    private final WorkflowHttpInvoker httpInvoker;

    // 当前 execute() 调用中已提交但未完成的任务数
    private final AtomicInteger inFlight = new AtomicInteger();

    /** 节点执行器注册表（按类型分发）。 */
    private final Map<WorkflowNodeType, NodeExecutor> executorRegistry = new ConcurrentHashMap<>();

    /**
     * 构造工作流执行器。
     *
     * @param agentExecutionPort
     *        Agent 执行端口
     * @param expressionEvaluator
     *        表达式求值器
     * @param httpInvoker
     *        HTTP 调用器
     */
    public WorkflowExecutor(AgentExecutionPort agentExecutionPort, WorkflowExpressionEvaluator expressionEvaluator,
            WorkflowHttpInvoker httpInvoker) {
        this.agentExecutionPort = agentExecutionPort;
        this.expressionEvaluator = expressionEvaluator;
        this.httpInvoker = httpInvoker;
        executorRegistry.put(WorkflowNodeType.AGENT, this::runAgentNode);
        executorRegistry.put(WorkflowNodeType.HTTP, this::runHttpNode);
        executorRegistry.put(WorkflowNodeType.DELAY, this::runDelayNode);
        executorRegistry.put(WorkflowNodeType.MANUAL, this::runManualNode);
    }

    /**
     * 执行工作流实例（阻塞直到实例达到终态或阻塞态；幂等，可重复调用以从 Checkpoint 继续推进）。
     *
     * @param instance
     *        工作流实例
     */
    public void execute(WorkflowInstance instance) {
        LogUtils.interfaceLog("工作流执行开始 instanceId={} code={}", instance.getId(), instance.getCode());

        inFlight.set(0);
        try {
            // 崩溃中断的 RUNNING 节点复位为 PENDING，保证可恢复
            instance.resetInterruptedNodes();

            for (var execution : instance.getNodeExecutionList()) {
                if (instance.canExecuteNode(execution.getNodeKey())) {
                    submitNodeExecution(instance, execution.getNodeKey());
                }
            }

            waitForCompletion(instance);
            instance.evaluateStatus();
            LogUtils.interfaceLog("工作流执行结束 instanceId={} status={}", instance.getId(), instance.getStatus());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("工作流执行被中断", e);
        } catch (Exception e) {
            LogUtils.error("工作流执行异常 instanceId={}", instance.getId(), e);
            throw new RuntimeException("工作流执行失败: " + e.getMessage(), e);
        }
    }

    /**
     * 等待所有已提交节点执行完毕（含重试提交）。
     */
    private void waitForCompletion(WorkflowInstance instance) throws InterruptedException {
        while (inFlight.get() > 0) {
            Thread.sleep(50);
        }
    }

    /**
     * 提交一个节点的异步执行（仅当节点当前可运行且处于 PENDING）。
     */
    private void submitNodeExecution(WorkflowInstance instance, String nodeKey) {
        if (!instance.canExecuteNode(nodeKey)) {
            return;
        }
        instance.startNodeExecution(nodeKey);
        instance.recordEvent(WorkflowEvent.of(WorkflowEventType.NODE_STARTED, nodeKey, instance.getOperatorId()));
        inFlight.incrementAndGet();

        nodeExecutor.submit(() -> {
            Map<String, Object> baseConfig = instance.getNodeExecution(nodeKey).getNodeConfig();
            Map<String, Object> config = new LinkedHashMap<>(baseConfig);
            config.putAll(resolveInputMapping(instance, nodeKey));
            try {
                Map<String, Object> output = runNodeSafely(instance, nodeKey, config);
                // MANUAL 节点进入阻塞态，由审批驱动后续；不做完成与推进。
                if (instance.getNodeExecution(nodeKey).getStatus() != WorkflowNodeExecutionStatus.BLOCKED) {
                    instance.completeNodeExecution(nodeKey, output);
                    applyOutputMapping(instance, nodeKey, output);
                    instance.recordEvent(WorkflowEvent.of(WorkflowEventType.NODE_SUCCEEDED, nodeKey,
                            instance.getOperatorId(), Map.of("output", output)));
                    checkAndTriggerNextNodes(instance, nodeKey);
                }
            } catch (Throwable t) {
                handleNodeFailure(instance, nodeKey, config, t);
            } finally {
                inFlight.decrementAndGet();
            }
        });
    }

    /**
     * 执行节点（含超时约束），返回节点输出。
     */
    private Map<String, Object> runNodeSafely(WorkflowInstance instance, String nodeKey, Map<String, Object> config)
            throws Exception {
        int timeoutSeconds = intValue(config, "timeoutSeconds", 0);
        if (timeoutSeconds <= 0) {
            return runNode(instance, nodeKey, config);
        }
        FutureTask<Map<String, Object>> task = new FutureTask<>(() -> runNode(instance, nodeKey, config));
        nodeExecutor.submit(task);
        try {
            return task.get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            task.cancel(true);
            throw new IllegalStateException("节点执行超时（" + timeoutSeconds + " 秒）: " + nodeKey);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception ex) {
                throw ex;
            }
            throw new IllegalStateException("节点执行失败: " + nodeKey, cause);
        }
    }

    /**
     * 分发节点类型执行并返回输出。
     */
    private Map<String, Object> runNode(WorkflowInstance instance, String nodeKey, Map<String, Object> config)
            throws Exception {
        var execution = instance.getNodeExecution(nodeKey);
        var nodeType = WorkflowNodeType.valueOf(execution.getNodeType());
        var executor = executorRegistry.get(nodeType);
        if (executor == null) {
            throw new IllegalStateException("不支持的节点类型: " + nodeType);
        }
        return executor.run(instance, nodeKey, config);
    }

    private void handleNodeFailure(WorkflowInstance instance, String nodeKey, Map<String, Object> config, Throwable t) {
        String error = t.getMessage() == null ? t.toString() : t.getMessage();
        LogUtils.error("节点执行异常 instanceId={} nodeKey={} error={}", instance.getId(), nodeKey, error);
        instance.failNodeExecution(nodeKey, error);

        int retry = intValue(config, "retry", 0);
        if (instance.getNodeExecution(nodeKey).getAttempts() <= retry) {
            LogUtils.interfaceLog("节点重试 instanceId={} nodeKey={} attempts={}", instance.getId(), nodeKey,
                    instance.getNodeExecution(nodeKey).getAttempts());
            sleepQuietly(MAX_RETRY_DELAY_MS);
            instance.retryNodeExecution(nodeKey);
            submitNodeExecution(instance, nodeKey);
        }
    }

    /**
     * 检查并触发后续节点（无条件边恒走，条件边求解选定）。
     */
    private void checkAndTriggerNextNodes(WorkflowInstance instance, String nodeKey) {
        List<String> nextKeys = resolveNextNodeKeys(instance, nodeKey);
        for (String nextKey : nextKeys) {
            if (instance.canExecuteNode(nextKey)) {
                submitNodeExecution(instance, nextKey);
            }
        }
    }

    /**
     * 依据边条件求值出节点的下一跳：无条件边恒命中；条件边仅当表达式为真时命中。 至少存在一条无条件边时，条件边仅作补充（并行分支语义）。
     */
    private List<String> resolveNextNodeKeys(WorkflowInstance instance, String nodeKey) {
        Map<String, Object> context = instance.buildContext().root();
        List<String> nextKeys = new ArrayList<>();
        for (var edge : instance.getOutgoingEdges(nodeKey)) {
            boolean pass = !edge.hasCondition() || expressionEvaluator.evaluate(edge.getCondition(), context);
            if (pass && !nextKeys.contains(edge.getTo())) {
                nextKeys.add(edge.getTo());
            }
        }
        return nextKeys;
    }

    // ========== 节点执行器 ==========

    /** 节点执行返回其输出（供写入节点执行记录）。 */
    @FunctionalInterface
    interface NodeExecutor {
        Map<String, Object> run(WorkflowInstance instance, String nodeKey, Map<String, Object> config) throws Exception;
    }

    /**
     * AGENT 节点：经 Agent 执行端口（单次或流式）在工具白名单与最大步数内自由决策。
     */
    private Map<String, Object> runAgentNode(WorkflowInstance instance, String nodeKey, Map<String, Object> config) {
        var prompt = (String) config.get("prompt");
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("AGENT 节点缺少 prompt");
        }
        Map<String, Object> context = instance.buildContext().root();
        String renderedPrompt = expressionEvaluator.renderTemplate(prompt, context);
        String systemPrompt = renderNullable(config.get("systemPrompt"), context);
        List<String> allowedTools = stringList(config.get("allowedTools"));
        int maxSteps = intValue(config, "maxSteps", 10);
        boolean stream = Boolean.TRUE.equals(config.get("stream"));

        LogUtils.interfaceLog("执行 AGENT 节点 instanceId={} nodeKey={} stream={} prompt={}", instance.getId(), nodeKey,
                stream, renderedPrompt);

        var request = new AgentExecutionRequest(renderedPrompt, systemPrompt, allowedTools, maxSteps,
                Map.of("nodeKey", nodeKey));

        AgentExecutionResult result = stream ? collectStream(request) : agentExecutionPort.execute(request);

        var output = new LinkedHashMap<String, Object>();
        output.put("result", result.getText());
        output.putAll(result.getMetadata());
        return output;
    }

    private AgentExecutionResult collectStream(AgentExecutionRequest request) {
        var buffer = new StringBuilder();
        var done = new CompletableFuture<AgentExecutionResult>();
        agentExecutionPort.executeStream(request, new AgentStreamListener() {
            @Override
            public void onChunk(AgentStreamEvent event) {
                buffer.append(event.getDelta());
            }

            @Override
            public void onComplete(AgentExecutionResult result) {
                done.complete(new AgentExecutionResult(buffer.toString(), result.getMetadata()));
            }

            @Override
            public void onError(Throwable throwable) {
                done.completeExceptionally(throwable);
            }
        });
        return done.join();
    }

    /**
     * HTTP 节点：调用外部 HTTP 接口，URL/请求头/请求体支持上下文模板。
     */
    private Map<String, Object> runHttpNode(WorkflowInstance instance, String nodeKey, Map<String, Object> config) {
        Map<String, Object> context = instance.buildContext().root();
        var method = render(config.getOrDefault("method", "GET"), context).toUpperCase();
        var url = render(config.get("url"), context);
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("HTTP 节点缺少 url");
        }
        Map<String, String> headers = renderHeaders(config.get("headers"), context);
        Object body = renderDeep(config.get("body"), context);

        LogUtils.interfaceLog("执行 HTTP 节点 instanceId={} nodeKey={} {} {}", instance.getId(), nodeKey, method, url);

        WorkflowHttpInvoker.HttpInvokeResult response = httpInvoker.invoke(method, url, headers, body);

        LogUtils.interfaceLog("HTTP 节点完成 instanceId={} nodeKey={} status={}", instance.getId(), nodeKey,
                response.statusCode());

        var output = new LinkedHashMap<String, Object>();
        output.put("statusCode", response.statusCode());
        output.putIfAbsent("body", response.body());
        output.put("headers", response.headers());
        return output;
    }

    /**
     * DELAY 节点：按配置秒数等待。
     */
    private Map<String, Object> runDelayNode(WorkflowInstance instance, String nodeKey, Map<String, Object> config)
            throws InterruptedException {
        Map<String, Object> context = instance.buildContext().root();
        long seconds = longValue(config.get("seconds"), context);
        if (seconds < 0) {
            throw new IllegalArgumentException("DELAY 节点 seconds 不能为负数");
        }
        LogUtils.interfaceLog("执行 DELAY 节点 instanceId={} nodeKey={} seconds={}", instance.getId(), nodeKey, seconds);
        Thread.sleep(TimeUnit.SECONDS.toMillis(seconds));
        var output = new LinkedHashMap<String, Object>();
        output.put("sleepSeconds", (double) seconds);
        return output;
    }

    /**
     * MANUAL 节点：阻塞等待人工审批（输出由审批结果写入，拒绝时经条件边路由到驳回分支）。
     */
    private Map<String, Object> runManualNode(WorkflowInstance instance, String nodeKey, Map<String, Object> config) {
        LogUtils.interfaceLog("执行 MANUAL 节点 instanceId={} nodeKey={} 进入阻塞等待审批", instance.getId(), nodeKey);
        instance.blockNodeExecution(nodeKey);
        return Map.of();
    }

    // ========== 工具方法 ==========

    private String render(Object value, Map<String, Object> context) {
        return value == null ? null : expressionEvaluator.renderTemplate(String.valueOf(value), context);
    }

    private String renderNullable(Object value, Map<String, Object> context) {
        String rendered = render(value, context);
        return rendered == null || rendered.isBlank() ? null : rendered;
    }

    private Object renderDeep(Object value, Map<String, Object> context) {
        if (value instanceof String) {
            return render(value, context);
        }
        if (value instanceof Map<?, ?> map) {
            var out = new LinkedHashMap<String, Object>();
            for (var entry : map.entrySet()) {
                out.put(String.valueOf(entry.getKey()), renderDeep(entry.getValue(), context));
            }
            return out;
        }
        if (value instanceof List<?> list) {
            var out = new ArrayList<>();
            for (Object item : list) {
                out.add(renderDeep(item, context));
            }
            return out;
        }
        return value;
    }

    private Map<String, String> renderHeaders(Object value, Map<String, Object> context) {
        var out = new LinkedHashMap<String, String>();
        if (value instanceof Map<?, ?> map) {
            for (var entry : map.entrySet()) {
                String rendered = render(entry.getValue(), context);
                if (rendered != null) {
                    out.put(String.valueOf(entry.getKey()), rendered);
                }
            }
        }
        return out;
    }

    private List<String> stringList(Object value) {
        if (value instanceof List<?> list) {
            var out = new ArrayList<String>();
            for (Object item : list) {
                if (item != null) {
                    out.add(String.valueOf(item));
                }
            }
            return out;
        }
        return List.of();
    }

    private int intValue(Map<String, Object> config, String key, int defaultValue) {
        Object value = config.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private long longValue(Object value, Map<String, Object> context) {
        String rendered = render(value, context);
        if (rendered == null || rendered.isBlank()) {
            return 0L;
        }
        return Long.parseLong(rendered.trim());
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 应用 Output Mapping：将节点输出写回上下文 variables/steps。
     */
    private void applyOutputMapping(WorkflowInstance instance, String nodeKey, Map<String, Object> output) {
        var nodeSpec = instance.getGraph().nodeIndex().get(nodeKey);
        if (nodeSpec == null || nodeSpec.getOutputMapping().isEmpty()) {
            return;
        }
        var ctx = instance.buildContext();
        for (var entry : nodeSpec.getOutputMapping().entrySet()) {
            String targetPath = entry.getKey();
            String valueExpr = String.valueOf(entry.getValue());
            Object resolved = expressionEvaluator.evaluateValue(valueExpr, ctx.root());
            if (targetPath.startsWith("variables.")) {
                ctx.setVariable(targetPath.substring("variables.".length()), resolved);
            } else if (targetPath.startsWith("steps.")) {
                String[] parts = targetPath.split("\\.");
                if (parts.length == 4 && "output".equals(parts[2])) {
                    ctx.setStepField(parts[1], parts[3], resolved);
                }
            } else {
                ctx.setVariable(targetPath, resolved);
            }
            instance.recordEvent(WorkflowEvent.of(WorkflowEventType.VARIABLE_CHANGED, nodeKey, instance.getOperatorId(),
                    Map.of("path", targetPath, "value", resolved == null ? "" : resolved)));
        }
        instance.setVariables(ctx.getVariables());
    }

    /**
     * 解析 Input Mapping：将节点入参字段从上下文中投影出来。
     */
    private Map<String, Object> resolveInputMapping(WorkflowInstance instance, String nodeKey) {
        var nodeSpec = instance.getGraph().nodeIndex().get(nodeKey);
        if (nodeSpec == null || nodeSpec.getInputMapping().isEmpty()) {
            return Map.of();
        }
        var ctx = instance.buildContext();
        var result = new LinkedHashMap<String, Object>();
        for (var entry : nodeSpec.getInputMapping().entrySet()) {
            String paramName = entry.getKey();
            String expr = String.valueOf(entry.getValue());
            Object resolved = expressionEvaluator.evaluateValue(expr, ctx.root());
            result.put(paramName, resolved);
        }
        return result;
    }

    /**
     * 关闭执行器线程池（应用关闭时调用）。
     */
    public void shutdown() {
        nodeExecutor.shutdown();
        try {
            if (!nodeExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                nodeExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            nodeExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}