package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;
import java.util.concurrent.RecursiveAction;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowEventType;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowEvent;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionPort;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionRequest;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionResult;
import org.springframework.stereotype.Component;

/**
 * 工作流执行器（支持原生环执行）。
 *
 * <p>
 * 基于 {@link ForkJoinPool} 的递归任务模型（work-stealing），支持：
 * </p>
 *
 * <ul>
 * <li>DAG 并行推进：可运行节点并行提交，依赖节点自动等待</li>
 * <li>DELAY 节点阻塞：通过 {@link ForkJoinPool#managedBlock} 实现线程可窃取</li>
 * <li>原生环执行：SCC 检测识别环，回边 loop_control 提供计数器/超时/跳转兜底</li>
 * <li>Agent Island 执行：constraints 三重上限（迭代/时间/成本）</li>
 * </ul>
 */
@Component
public class WorkflowExecutor {

    private static final int MAX_RETRY_DELAY_MS = 200;

    private final ForkJoinPool nodeExecutor;

    private final AgentExecutionPort agentExecutionPort;

    private final WorkflowExpressionEvaluator expressionEvaluator;

    private final WorkflowHttpInvoker httpInvoker;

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
        this.nodeExecutor = new ForkJoinPool(Math.max(8, Runtime.getRuntime().availableProcessors()));
        this.agentExecutionPort = agentExecutionPort;
        this.expressionEvaluator = expressionEvaluator;
        this.httpInvoker = httpInvoker;

        executorRegistry.put(WorkflowNodeType.STATIC_TASK, this::runStaticTaskNode);
        executorRegistry.put(WorkflowNodeType.BOUNDED_FOREACH, this::runBoundedForeachNode);
        executorRegistry.put(WorkflowNodeType.BOUNDED_RETRY_LOOP, this::runBoundedRetryLoopNode);
        executorRegistry.put(WorkflowNodeType.CONDITIONAL_BRANCH, this::runConditionalBranchNode);
        executorRegistry.put(WorkflowNodeType.AGENT_ISLAND, this::runAgentIslandNode);
        executorRegistry.put(WorkflowNodeType.DELAY, this::runDelayNode);
        executorRegistry.put(WorkflowNodeType.HTTP, this::runHttpNode);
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

        try {
            instance.resetInterruptedNodes();

            // 规划期静态分析：识别环、校验合法性、建立执行元数据
            ExecutionPlan plan = ExecutionPlan.build(instance.getGraph());

            // 收集所有初始可运行节点的任务
            List<RecursiveAction> initialTasks = new ArrayList<>();
            for (var execution : instance.getNodeExecutionList()) {
                if (instance.canExecuteNode(execution.getNodeKey())) {
                    initialTasks.add(new NodeExecutionTask(instance, execution.getNodeKey(), plan));
                }
            }

            // 通过 ForkJoinTask.invokeAll 并行执行（work-stealing 自动调度）
            if (!initialTasks.isEmpty()) {
                ForkJoinTask.invokeAll(initialTasks.toArray(new RecursiveAction[0]));
            }

            instance.evaluateStatus();
            LogUtils.interfaceLog("工作流执行结束 instanceId={} status={}", instance.getId(), instance.getStatus());
        } catch (Exception e) {
            LogUtils.error("工作流执行异常 instanceId={}", instance.getId(), e);
            throw new RuntimeException("工作流执行失败: " + e.getMessage(), e);
        }
    }

    // ========== 执行计划（静态分析产物） ==========

    /**
     * 执行计划：包含 SCC 识别、环头、回边、loop_control 等静态信息。
     */
    private static class ExecutionPlan {
        final Map<String, Set<String>> adjacency;
        final Map<String, Set<String>> reverseAdjacency;
        final Map<String, LoopInfo> loopInfoByHeader; // header -> LoopInfo
        final Map<String, String> nodeToLoopHeader; // nodeKey -> loopHeader (或 null)
        final Set<String> agentIslandNodes;

        private ExecutionPlan(Map<String, Set<String>> adjacency, Map<String, Set<String>> reverseAdjacency,
                Map<String, LoopInfo> loopInfoByHeader, Map<String, String> nodeToLoopHeader,
                Set<String> agentIslandNodes) {
            this.adjacency = adjacency;
            this.reverseAdjacency = reverseAdjacency;
            this.loopInfoByHeader = loopInfoByHeader;
            this.nodeToLoopHeader = nodeToLoopHeader;
            this.agentIslandNodes = agentIslandNodes;
        }

        static ExecutionPlan build(WorkflowGraph graph) {
            // 1. 构建邻接表
            Map<String, Set<String>> adjacency = new HashMap<>();
            Map<String, Set<String>> reverseAdjacency = new HashMap<>();
            for (WorkflowEdgeSpec edge : graph.getEdges()) {
                adjacency.computeIfAbsent(edge.getFrom(), k -> new HashSet<>()).add(edge.getTo());
                reverseAdjacency.computeIfAbsent(edge.getTo(), k -> new HashSet<>()).add(edge.getFrom());
            }
            // 确保所有节点都在表中
            for (WorkflowNodeSpec node : graph.getNodes()) {
                adjacency.putIfAbsent(node.getKey(), new HashSet<>());
                reverseAdjacency.putIfAbsent(node.getKey(), new HashSet<>());
            }

            // 2. Tarjan SCC 检测非平凡 SCC（环）
            List<Set<String>> sccs = tarjanSCC(adjacency, graph.allNodeKeys());

            // 3. 为每个环建立 LoopInfo
            Map<String, LoopInfo> loopInfoByHeader = new HashMap<>();
            Map<String, String> nodeToLoopHeader = new HashMap<>();
            for (Set<String> scc : sccs) {
                if (scc.size() == 1
                        && !adjacency.getOrDefault(scc.iterator().next(), Set.of()).contains(scc.iterator().next())) {
                    continue; // 单节点无自环
                }
                // 找环头（外部入口唯一指向的节点，或入度最小的节点）
                String header = findLoopHeader(graph, scc, adjacency, reverseAdjacency);
                LoopInfo loopInfo = new LoopInfo(scc, header, graph);
                loopInfoByHeader.put(header, loopInfo);
                for (String nodeKey : scc) {
                    nodeToLoopHeader.put(nodeKey, header);
                }
            }

            // 4. 收集 agent_island 节点
            Set<String> agentIslandNodes = new HashSet<>();
            for (WorkflowNodeSpec node : graph.getNodes()) {
                if (node.isAgentIsland()) {
                    agentIslandNodes.add(node.getKey());
                }
            }

            return new ExecutionPlan(adjacency, reverseAdjacency, loopInfoByHeader, nodeToLoopHeader, agentIslandNodes);
        }

        private static String findLoopHeader(WorkflowGraph graph, Set<String> scc, Map<String, Set<String>> adjacency,
                Map<String, Set<String>> reverseAdjacency) {
            // 找外部入口指向的节点
            Set<String> externalEntries = new HashSet<>();
            for (String node : scc) {
                for (String pred : reverseAdjacency.getOrDefault(node, Set.of())) {
                    if (!scc.contains(pred)) {
                        externalEntries.add(node);
                    }
                }
            }
            if (externalEntries.size() == 1) {
                return externalEntries.iterator().next();
            }
            // 无外部入口或多入口（已在 Validator 校验），取 SCC 内入度最小的
            String header = null;
            int minInDegree = Integer.MAX_VALUE;
            for (String node : scc) {
                int inDeg = 0;
                for (String pred : reverseAdjacency.getOrDefault(node, Set.of())) {
                    if (scc.contains(pred)) {
                        inDeg++;
                    }
                }
                if (inDeg < minInDegree) {
                    minInDegree = inDeg;
                    header = node;
                }
            }
            return header != null ? header : scc.iterator().next();
        }

        private static List<Set<String>> tarjanSCC(Map<String, Set<String>> adjacency, Set<String> keys) {
            Map<String, Integer> index = new HashMap<>();
            Map<String, Integer> lowlink = new HashMap<>();
            Set<String> onStack = new HashSet<>();
            ArrayDeque<String> stack = new ArrayDeque<>();
            List<Set<String>> sccs = new ArrayList<>();
            int[] idx = { 0 };

            for (String v : keys) {
                if (!index.containsKey(v)) {
                    strongConnect(v, adjacency, index, lowlink, onStack, stack, sccs, idx);
                }
            }
            return sccs;
        }

        private static void strongConnect(String v, Map<String, Set<String>> adjacency, Map<String, Integer> index,
                Map<String, Integer> lowlink, Set<String> onStack, ArrayDeque<String> stack, List<Set<String>> sccs,
                int[] idx) {
            index.put(v, idx[0]);
            lowlink.put(v, idx[0]);
            idx[0]++;
            stack.push(v);
            onStack.add(v);

            for (String w : adjacency.getOrDefault(v, Set.of())) {
                if (!index.containsKey(w)) {
                    strongConnect(w, adjacency, index, lowlink, onStack, stack, sccs, idx);
                    lowlink.put(v, Math.min(lowlink.get(v), lowlink.get(w)));
                } else if (onStack.contains(w)) {
                    lowlink.put(v, Math.min(lowlink.get(v), index.get(w)));
                }
            }

            if (lowlink.get(v).equals(index.get(v))) {
                Set<String> scc = new LinkedHashSet<>();
                String w;
                do {
                    w = stack.pop();
                    onStack.remove(w);
                    scc.add(w);
                } while (!w.equals(v));
                sccs.add(scc);
            }
        }
    }

    /**
     * 环执行信息。
     */
    private static class LoopInfo {
        final Set<String> nodes; // 环内所有节点
        final String header; // 环头
        final List<BackEdge> backEdges; // 指向 header 的回边
        final List<WorkflowEdgeSpec> exitEdges; // 从环内指向外部的边

        LoopInfo(Set<String> nodes, String header, WorkflowGraph graph) {
            this.nodes = Set.copyOf(nodes);
            this.header = header;
            this.backEdges = new ArrayList<>();
            this.exitEdges = new ArrayList<>();

            for (WorkflowEdgeSpec edge : graph.getEdges()) {
                if (nodes.contains(edge.getFrom()) && nodes.contains(edge.getTo())) {
                    if (header.equals(edge.getTo()) && edge.isBackEdge()) {
                        backEdges.add(new BackEdge(edge));
                    }
                } else if (nodes.contains(edge.getFrom()) && !nodes.contains(edge.getTo())) {
                    exitEdges.add(edge);
                }
            }
        }

        BackEdge getPrimaryBackEdge() {
            return backEdges.isEmpty() ? null : backEdges.get(0);
        }
    }

    /**
     * 回边运行时状态。
     */
    private static class BackEdge {
        final WorkflowEdgeSpec edge;
        final WorkflowEdgeSpec.LoopControl loopControl;
        final AtomicInteger iterationCount = new AtomicInteger(0);
        final long startTimeMs = System.currentTimeMillis();

        BackEdge(WorkflowEdgeSpec edge) {
            this.edge = edge;
            this.loopControl = edge.getLoopControl();
        }

        boolean isExhausted() {
            if (loopControl.maxIterations() != null && iterationCount.get() >= loopControl.maxIterations()) {
                return true;
            }
            if (loopControl.maxWallClockSeconds() != null) {
                long elapsed = (System.currentTimeMillis() - startTimeMs) / 1000;
                if (elapsed >= loopControl.maxWallClockSeconds()) {
                    return true;
                }
            }
            return false;
        }

        boolean tryIncrement() {
            if (isExhausted()) {
                return false;
            }
            iterationCount.incrementAndGet();
            return true;
        }

        int getIterationCount() {
            return iterationCount.get();
        }
    }

    // ========== 递归任务 ==========

    /**
     * 节点执行递归任务（支持环执行）。
     */
    private class NodeExecutionTask extends RecursiveAction {

        private static final long serialVersionUID = 1L;

        private final WorkflowInstance instance;
        private final String nodeKey;
        private final ExecutionPlan plan;

        NodeExecutionTask(WorkflowInstance instance, String nodeKey, ExecutionPlan plan) {
            this.instance = instance;
            this.nodeKey = nodeKey;
            this.plan = plan;
        }

        @Override
        protected void compute() {
            instance.startNodeExecution(nodeKey);
            instance.recordEvent(WorkflowEvent.of(WorkflowEventType.NODE_STARTED, nodeKey, instance.getOperatorId()));

            Map<String, Object> config = new LinkedHashMap<>();
            try {
                config.putAll(instance.getNodeExecution(nodeKey).getNodeConfig());
                config.putAll(resolveInputMapping(instance, nodeKey));

                Map<String, Object> output = runNodeSafely(instance, nodeKey, config);

                // MANUAL 节点进入阻塞态，由审批驱动后续；不做完成与推进。
                if (instance.getNodeExecution(nodeKey).getStatus() != WorkflowNodeExecutionStatus.BLOCKED) {
                    instance.completeNodeExecution(nodeKey, output);
                    applyOutputMapping(instance, nodeKey, output);
                    instance.recordEvent(WorkflowEvent.of(WorkflowEventType.NODE_SUCCEEDED, nodeKey,
                            instance.getOperatorId(), Map.of("output", output)));

                    // 触发后续节点并递归执行（含环处理）
                    List<RecursiveAction> nextTasks = collectNextTasks(instance, nodeKey, plan);
                    if (!nextTasks.isEmpty()) {
                        invokeAll(nextTasks.toArray(new RecursiveAction[0]));
                    }
                }
            } catch (Throwable t) {
                handleNodeFailure(instance, nodeKey, config, t);
                // 重试：如果 handleNodeFailure 将节点重置为 PENDING，提交重试任务
                if (instance.canExecuteNode(nodeKey)) {
                    invokeAll(new NodeExecutionTask(instance, nodeKey, plan));
                }
            }
        }
    }

    /**
     * 收集节点执行完毕后应触发的后续节点任务（含环的回边处理）。
     */
    private List<RecursiveAction> collectNextTasks(WorkflowInstance instance, String completedNodeKey,
            ExecutionPlan plan) {
        List<String> nextKeys = resolveNextNodeKeys(instance, completedNodeKey);
        List<RecursiveAction> tasks = new ArrayList<>();

        // 检查完成的节点是否在某个环内
        String loopHeader = plan.nodeToLoopHeader.get(completedNodeKey);
        if (loopHeader != null) {
            LoopInfo loopInfo = plan.loopInfoByHeader.get(loopHeader);
            // 检查是否走的是回边
            for (String nextKey : nextKeys) {
                if (nextKey.equals(loopHeader)) {
                    // 走回边：检查 loop_control
                    BackEdge backEdge = loopInfo.getPrimaryBackEdge();
                    if (backEdge != null) {
                        if (backEdge.tryIncrement()) {
                            // 未耗尽，继续下一轮
                            if (instance.canExecuteNode(nextKey)) {
                                tasks.add(new NodeExecutionTask(instance, nextKey, plan));
                            }
                        } else {
                            // 耗尽：走 on_exhausted 跳转
                            String exhaustedTarget = backEdge.loopControl.onExhausted();
                            if (exhaustedTarget != null && !exhaustedTarget.isBlank()) {
                                LogUtils.interfaceLog("环 {} 回边耗尽，跳转到 on_exhausted={}", loopHeader, exhaustedTarget);
                                if (instance.canExecuteNode(exhaustedTarget)) {
                                    tasks.add(new NodeExecutionTask(instance, exhaustedTarget, plan));
                                }
                            } else {
                                LogUtils.error("环 {} 回边耗尽但未配置 on_exhausted，实例将阻塞", loopHeader);
                            }
                        }
                        continue; // 回边已处理，不再作为普通下游
                    }
                }
                // 普通出口边或非回边
                if (instance.canExecuteNode(nextKey)) {
                    tasks.add(new NodeExecutionTask(instance, nextKey, plan));
                }
            }
        } else {
            // 不在环内，正常推进
            for (String nextKey : nextKeys) {
                if (instance.canExecuteNode(nextKey)) {
                    tasks.add(new NodeExecutionTask(instance, nextKey, plan));
                }
            }
        }
        return tasks;
    }

    // ========== 节点执行 ==========

    private Map<String, Object> runNodeSafely(WorkflowInstance instance, String nodeKey, Map<String, Object> config)
            throws Exception {
        var execution = instance.getNodeExecution(nodeKey);
        var nodeType = WorkflowNodeType.valueOf(execution.getNodeType());
        var executor = executorRegistry.get(nodeType);
        if (executor == null) {
            throw new IllegalStateException("不支持的节点类型: " + nodeType);
        }
        int timeoutSeconds = intValue(config, "timeoutSeconds", 0);
        if (timeoutSeconds <= 0) {
            return executor.run(instance, nodeKey, config);
        }
        var task = new java.util.concurrent.FutureTask<>(() -> executor.run(instance, nodeKey, config));
        new Thread(task, "wf-timeout-" + nodeKey).start();
        try {
            return task.get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException e) {
            task.cancel(true);
            throw new IllegalStateException("节点执行超时（" + timeoutSeconds + " 秒）: " + nodeKey);
        } catch (java.util.concurrent.ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception ex) {
                throw ex;
            }
            throw new IllegalStateException("节点执行失败: " + nodeKey, cause);
        }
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

    @FunctionalInterface
    interface NodeExecutor {
        Map<String, Object> run(WorkflowInstance instance, String nodeKey, Map<String, Object> config) throws Exception;
    }

    /**
     * STATIC_TASK：静态原子任务（shell/sql/python/http/container 等）。 通过 executor
     * 字段区分具体执行方式，这里简化为 HTTP 调用示例。
     */
    private Map<String, Object> runStaticTaskNode(WorkflowInstance instance, String nodeKey,
            Map<String, Object> config) {
        String executor = (String) config.getOrDefault("executor", "http");
        Map<String, Object> context = instance.buildContext().root();

        switch (executor) {
            case "shell" -> {
                String command = render(config.get("command"), context);
                // 实际应调用 ShellExecutor，这里简化返回
                return Map.of("command", command, "status", "executed");
            }
            case "sql" -> {
                String command = render(config.get("command"), context);
                return Map.of("command", command, "status", "executed");
            }
            case "python" -> {
                String command = render(config.get("command"), context);
                return Map.of("command", command, "status", "executed");
            }
            case "container" -> {
                String image = render(config.get("image"), context);
                return Map.of("image", image, "status", "executed");
            }
            default -> {
                // HTTP 兼容
                return runHttpNode(instance, nodeKey, config);
            }
        }
    }

    /**
     * BOUNDED_FOREACH：有界 foreach，规划期已展开为静态任务，运行时仅作标记。 实际执行时，前端/规划器应已将其展开为多个
     * STATIC_TASK 节点。 这里仅作兼容：记录日志并返回空输出。
     */
    private Map<String, Object> runBoundedForeachNode(WorkflowInstance instance, String nodeKey,
            Map<String, Object> config) {
        LogUtils.interfaceLog("BOUNDED_FOREACH 节点已在规划期展开，运行时无操作: {}", nodeKey);
        return Map.of("expanded", true);
    }

    /**
     * BOUNDED_RETRY_LOOP：有界重试循环，规划期已展开，运行时仅作标记。
     */
    private Map<String, Object> runBoundedRetryLoopNode(WorkflowInstance instance, String nodeKey,
            Map<String, Object> config) {
        LogUtils.interfaceLog("BOUNDED_RETRY_LOOP 节点已在规划期展开，运行时无操作: {}", nodeKey);
        return Map.of("expanded", true);
    }

    /**
     * CONDITIONAL_BRANCH：条件分支，仅求值不执行实质逻辑，路由由边条件决定。 返回条件求值结果供调试。
     */
    private Map<String, Object> runConditionalBranchNode(WorkflowInstance instance, String nodeKey,
            Map<String, Object> config) {
        String condition = (String) config.get("condition");
        Map<String, Object> context = instance.buildContext().root();
        boolean result = false;
        if (condition != null && !condition.isBlank()) {
            result = expressionEvaluator.evaluate(condition, context);
        }
        LogUtils.interfaceLog("CONDITIONAL_BRANCH {} 求值结果: {}", nodeKey, result);
        return Map.of("conditionResult", result);
    }

    /**
     * AGENT_ISLAND：无界孤岛，约束由 constraints 三重上限保证。
     */
    private Map<String, Object> runAgentIslandNode(WorkflowInstance instance, String nodeKey,
            Map<String, Object> config) {
        String goal = (String) config.get("goal");
        if (goal == null || goal.isBlank()) {
            throw new IllegalArgumentException("AGENT_ISLAND 节点缺少 goal");
        }
        Map<String, Object> context = instance.buildContext().root();
        String renderedGoal = expressionEvaluator.renderTemplate(goal, context);
        String systemPrompt = renderNullable(config.get("systemPrompt"), context);
        List<String> allowedTools = stringList(config.get("allowedTools"));

        // 读取 constraints
        int maxIterations = intValue(config, "maxIterations", 30);
        int timeoutSeconds = intValue(config, "timeoutSeconds", 900);
        double maxCostUsd = doubleValue(config, "maxCostUsd", 5.0);

        LogUtils.interfaceLog("执行 AGENT_ISLAND 节点 instanceId={} nodeKey={} maxIterations={} timeout={} maxCost={}",
                instance.getId(), nodeKey, maxIterations, timeoutSeconds, maxCostUsd);

        // 幂等性键
        String idempotencyKey = (String) config.get("idempotencyKey");
        if (idempotencyKey != null) {
            idempotencyKey = expressionEvaluator.renderTemplate(idempotencyKey, context);
        } else {
            idempotencyKey = instance.getId() + "-" + nodeKey;
        }

        var request = new AgentExecutionRequest(renderedGoal, systemPrompt, allowedTools, maxIterations,
                Map.of("nodeKey", nodeKey, "idempotencyKey", idempotencyKey, "maxCostUsd", maxCostUsd));

        AgentExecutionResult result;
        try {
            // 带超时执行
            var future = new java.util.concurrent.FutureTask<>(() -> agentExecutionPort.execute(request));
            new Thread(future, "wf-agent-island-" + nodeKey).start();
            result = future.get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException e) {
            String violation = config.getOrDefault("onConstraintViolation", "fail").toString();
            if ("best_effort_return".equals(violation)) {
                // 尝试获取部分结果（Agent 需支持流式中断）
                return Map.of("status", "timeout", "partial", true);
            }
            throw new IllegalStateException("AGENT_ISLAND 执行超时（" + timeoutSeconds + " 秒）: " + nodeKey);
        } catch (Exception e) {
            throw new IllegalStateException("AGENT_ISLAND 执行失败: " + nodeKey, e);
        }

        // 校验输出 schema
        // 简化：实际应按 outputSchema 做 JSON Schema 校验

        var output = new LinkedHashMap<String, Object>();
        output.put("result", result.getText());
        output.putAll(result.getMetadata());
        output.put("status", "completed");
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

        ForkJoinPool.managedBlock(new ForkJoinPool.ManagedBlocker() {
            private boolean released = false;

            @Override
            public boolean isReleasable() {
                return released;
            }

            @Override
            public boolean block() throws InterruptedException {
                Thread.sleep(TimeUnit.SECONDS.toMillis(seconds));
                released = true;
                return true;
            }
        });

        var output = new LinkedHashMap<String, Object>();
        output.put("sleepSeconds", (double) seconds);
        return output;
    }

    /**
     * HTTP 节点：调用外部 HTTP 接口。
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
     * MANUAL 节点：阻塞等待人工审批。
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

    private double doubleValue(Map<String, Object> config, String key, double defaultValue) {
        Object value = config.get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Double.parseDouble(text.trim());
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
     * 应用 Output Mapping。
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
     * 解析 Input Mapping。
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
     * 关闭执行器线程池。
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