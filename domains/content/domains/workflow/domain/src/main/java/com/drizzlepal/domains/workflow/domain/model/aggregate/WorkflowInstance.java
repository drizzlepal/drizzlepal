package com.drizzlepal.domains.workflow.domain.model.aggregate;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowNodeExecution;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowEvent;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowContext;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowInstanceException;

/**
 * 工作流实例聚合根。
 *
 * <p>
 * 负责管理实例的生命周期、节点执行状态流转、并发控制。 线程不安全，外部需自行同步或使用乐观锁。
 * </p>
 */
public class WorkflowInstance implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    private String workflowDefinitionId;
    private String code;
    private String name;
    private WorkflowTriggerSource triggerSource;
    private String operatorId;
    private WorkflowInstanceStatus status;
    private WorkflowGraph graph;
    private Map<String, WorkflowNodeExecution> nodeExecutions = new HashMap<>();
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private int version;

    /** 实例入参（来自发起命令）。 */
    private Map<String, Object> input = new HashMap<>();

    /** 跨节点共享变量（Output Mapping 可写回）。 */
    private Map<String, Object> variables = new HashMap<>();

    /** 执行事件历史（按时间线记录每个关键时点）。 */
    private List<WorkflowEvent> events = new ArrayList<>();

    /**
     * 创建新实例（工厂方法，无入参）。
     */
    public static WorkflowInstance create(String workflowDefinitionId, String code, String name,
            WorkflowTriggerSource triggerSource, String operatorId, WorkflowGraph graph) {
        return create(workflowDefinitionId, code, name, triggerSource, operatorId, graph, Map.of());
    }

    /**
     * 创建新实例（工厂方法，含入参）。
     */
    public static WorkflowInstance create(String workflowDefinitionId, String code, String name,
            WorkflowTriggerSource triggerSource, String operatorId, WorkflowGraph graph, Map<String, Object> input) {
        WorkflowInstance instance = new WorkflowInstance();
        instance.id = UUID.randomUUID().toString().replace("-", "");
        instance.workflowDefinitionId = workflowDefinitionId;
        instance.code = code;
        instance.name = name;
        instance.triggerSource = triggerSource == null ? WorkflowTriggerSource.MANUAL : triggerSource;
        instance.operatorId = operatorId;
        instance.status = WorkflowInstanceStatus.RUNNING;
        instance.graph = Objects.requireNonNull(graph, "graph cannot be null");
        instance.nodeExecutions = new HashMap<>();
        instance.startedAt = LocalDateTime.now();
        instance.createdAt = LocalDateTime.now();
        instance.updatedAt = LocalDateTime.now();
        instance.createdBy = operatorId;
        instance.updatedBy = operatorId;
        instance.version = 0;
        instance.input = input == null ? new HashMap<>() : new HashMap<>(input);

        // 初始化所有节点为 PENDING
        for (var nodeSpec : graph.getNodes()) {
            var execution = com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowNodeExecution
                    .createPending(nodeSpec.getKey(), nodeSpec.getName(), nodeSpec.getType().name(),
                            nodeSpec.getConfig());
            instance.nodeExecutions.put(nodeSpec.getKey(), execution);
        }
        return instance;
    }

    /**
     * 反序列化/重构用（基础设施层跨包调用，公开）。
     */
    public WorkflowInstance() {
        this.graph = null;
        this.nodeExecutions = new HashMap<>();
    }

    /**
     * 标记实例已创建，设置创建时间与操作人。
     *
     * @param operatorId
     *        操作人标识
     */
    public void markCreated(String operatorId) {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.createdBy = operatorId;
        this.updatedBy = operatorId;
    }

    /**
     * 标记实例已更新，刷新更新时间与操作人。
     *
     * @param operatorId
     *        操作人标识
     */
    public void markUpdated(String operatorId) {
        this.updatedAt = LocalDateTime.now();
        this.updatedBy = operatorId;
    }

    /**
     * 标记实例已删除（软删除预留）。
     *
     * @param operatorId
     *        操作人标识
     */
    public void markDeleted(String operatorId) {
        // 软删除标记，如果需要的话
    }

    // 领域行为方法

    // ---- 作用域路径工具 ----

    /**
     * 构造作用域路径。
     */
    public static String buildKey(String scopePath, String nodeKey) {
        return scopePath == null || scopePath.isBlank() ? nodeKey : scopePath + "." + nodeKey;
    }

    /**
     * 从路径中提取节点 key（最后一段）。
     */
    public static String extractNodeKey(String key) {
        if (key == null) {
            return null;
        }
        int dot = key.lastIndexOf('.');
        return dot < 0 ? key : key.substring(dot + 1);
    }

    /**
     * 从路径中提取作用域前缀。根作用域节点返回 null。
     */
    public static String extractScope(String key) {
        if (key == null) {
            return null;
        }
        int dot = key.lastIndexOf('.');
        return dot < 0 ? null : key.substring(0, dot);
    }

    /**
     * 获取循环节点指定迭代的子图路径。
     */
    public static String iterationScope(String loopKey, int iteration) {
        return loopKey + "#" + iteration;
    }

    /**
     * 在图（含递归 body）中查找指定 key 的节点。
     */
    private WorkflowNodeSpec findNodeInGraph(String key) {
        for (WorkflowNodeSpec node : graph.getNodes()) {
            if (node.getKey().equals(key)) {
                return node;
            }
        }
        return null;
    }

    /**
     * 在指定作用域内获取节点的上游节点。 新模型中环不再由 LOOP 节点承载，作用域路径用于标识环的迭代实例。
     */
    public List<String> getPrevNodeKeysInScope(String scopePath, String nodeKey) {
        // 新模型：环通过 SCC 识别，作用域路径格式为 loopHeader#iteration
        // 这里简化处理：返回根图中的上游节点
        return getPrevNodeKeys(nodeKey);
    }

    // ---- 可执行性判定（作用域感知） ----

    public List<String> getEntryNodeKeys() {
        return new ArrayList<>(graph.entryKeys());
    }

    /**
     * 获取指定节点的下游节点。
     */
    public List<String> getNextNodeKeys(String nodeKey) {
        return graph.getEdges().stream().filter(e -> e.getFrom().equals(nodeKey))
                .map(com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec::getTo).toList();
    }

    /**
     * 获取指定节点的上游节点。
     */
    public List<String> getPrevNodeKeys(String nodeKey) {
        return graph.getEdges().stream().filter(e -> e.getTo().equals(nodeKey))
                .map(com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec::getFrom).toList();
    }

    /**
     * 检查图中是否存在环（通过 SCC 检测）。 委托给 WorkflowGraphValidator。
     */
    public boolean hasCycles() {
        return com.drizzlepal.domains.workflow.domain.validator.WorkflowGraphValidator
                .computeMaxNestingDepth(graph) > 0;
    }

    /**
     * 判断指定路径的节点是否可以执行（作用域感知）。
     *
     * <p>
     * 对根作用域节点沿用原逻辑；对作用域节点在循环体子图内判定。
     * </p>
     */
    public boolean canExecuteNode(String key) {
        var execution = nodeExecutions.get(key);
        if (execution == null) {
            return false;
        }
        if (execution.getStatus() != WorkflowNodeExecutionStatus.PENDING) {
            return false;
        }
        String nodeKey = extractNodeKey(key);
        String scopePath = extractScope(key);
        List<String> prevKeys = scopePath == null
                ? getPrevNodeKeys(nodeKey)
                : getPrevNodeKeysInScope(scopePath, nodeKey);
        if (prevKeys.isEmpty() && scopePath != null) {
            // 作用域节点无上游（入口节点），只要 PENDING 就可执行
            return true;
        }
        return prevKeys.stream().allMatch(prevKey -> {
            String fullKey = buildKey(scopePath, prevKey);
            var prevExec = nodeExecutions.get(fullKey);
            return prevExec != null && prevExec.getStatus() == WorkflowNodeExecutionStatus.SUCCEEDED;
        });
    }

    /**
     * 标记节点开始执行。
     */
    public void startNodeExecution(String nodeKey) {
        var execution = nodeExecutions.get(nodeKey);
        if (execution == null) {
            throw new WorkflowInstanceException("节点不存在: " + nodeKey);
        }
        if (execution.getStatus() != WorkflowNodeExecutionStatus.PENDING) {
            throw new WorkflowInstanceException("节点状态不允许开始执行: " + execution.getStatus());
        }
        nodeExecutions.put(nodeKey, execution.markRunning());
        markUpdated(operatorId);
    }

    /**
     * 标记节点执行成功。
     */
    public void completeNodeExecution(String nodeKey, Map<String, Object> output) {
        var execution = nodeExecutions.get(nodeKey);
        if (execution == null) {
            throw new WorkflowInstanceException("节点不存在: " + nodeKey);
        }
        nodeExecutions.put(nodeKey, execution.markSucceeded(output));
        markUpdated(operatorId);
    }

    /**
     * 标记节点执行失败。
     */
    public void failNodeExecution(String nodeKey, String error) {
        var execution = nodeExecutions.get(nodeKey);
        if (execution == null) {
            throw new WorkflowInstanceException("节点不存在: " + nodeKey);
        }
        nodeExecutions.put(nodeKey, execution.markFailed(error));
        markUpdated(operatorId);
    }

    /**
     * 失败节点重置为待执行（重试用）：保留已尝试次数，后续 markRunning 会继续自增。
     */
    public void retryNodeExecution(String nodeKey) {
        var execution = nodeExecutions.get(nodeKey);
        if (execution == null) {
            throw new WorkflowInstanceException("节点不存在: " + nodeKey);
        }
        if (execution.getStatus() != WorkflowNodeExecutionStatus.FAILED) {
            throw new WorkflowInstanceException("仅失败节点可重试: " + execution.getStatus());
        }
        nodeExecutions.put(nodeKey, execution.markPending());
        markUpdated(operatorId);
    }

    /**
     * 将处于 RUNNING 的节点复位为待执行（进程重启恢复场景）： 崩溃前被中断的节点无终态，下次执行时从 PENDING 重新推进。
     */
    public void resetInterruptedNodes() {
        boolean changed = false;
        for (var entry : nodeExecutions.entrySet()) {
            if (entry.getValue().getStatus() == WorkflowNodeExecutionStatus.RUNNING) {
                nodeExecutions.put(entry.getKey(), entry.getValue().markPending());
                changed = true;
            }
        }
        if (changed) {
            markUpdated(operatorId);
        }
    }

    /**
     * 标记节点阻塞等待人工审批。
     */
    public void blockNodeExecution(String nodeKey) {
        var execution = nodeExecutions.get(nodeKey);
        if (execution == null) {
            throw new WorkflowInstanceException("节点不存在: " + nodeKey);
        }
        nodeExecutions.put(nodeKey, execution.markBlocked());
        markUpdated(operatorId);
    }

    /**
     * 人工审批通过/拒绝。
     */
    public void approveNodeExecution(String nodeKey, boolean approve, String comment, Map<String, Object> output) {
        var execution = nodeExecutions.get(nodeKey);
        if (execution == null) {
            throw new WorkflowInstanceException("节点不存在: " + nodeKey);
        }
        if (execution.getStatus() != WorkflowNodeExecutionStatus.BLOCKED) {
            throw new WorkflowInstanceException("节点非阻塞状态，无法审批: " + execution.getStatus());
        }
        var newOutput = new java.util.HashMap<>(output == null ? Map.of() : output);
        newOutput.put("approve", approve);
        newOutput.put("comment", comment == null ? "" : comment);
        nodeExecutions.put(nodeKey, execution.markSucceeded(newOutput));
        markUpdated(operatorId);
    }

    /**
     * 取消实例（将所有非终态节点置为 CANCELLED）。
     */
    public void cancel() {
        if (isTerminal()) {
            throw new WorkflowInstanceException("实例已处于终态，无法取消: " + status);
        }
        for (var entry : nodeExecutions.entrySet()) {
            var exec = entry.getValue();
            if (!exec.getStatus().isTerminal()) {
                nodeExecutions.put(entry.getKey(), exec.markCancelled());
            }
        }
        finish(WorkflowInstanceStatus.CANCELLED);
    }

    /**
     * 检查并更新实例整体状态。
     */
    public void evaluateStatus() {
        if (isTerminal()) {
            return;
        }

        boolean hasRunning = false;
        boolean hasBlocked = false;
        boolean hasFailed = false;
        boolean allSucceeded = true;

        for (var execution : nodeExecutions.values()) {
            var s = execution.getStatus();
            if (s == WorkflowNodeExecutionStatus.RUNNING) {
                hasRunning = true;
            }
            if (s == WorkflowNodeExecutionStatus.BLOCKED) {
                hasBlocked = true;
            }
            if (s == WorkflowNodeExecutionStatus.FAILED) {
                hasFailed = true;
            }
            if (s != WorkflowNodeExecutionStatus.SUCCEEDED) {
                allSucceeded = false;
            }
        }

        if (hasFailed) {
            finish(WorkflowInstanceStatus.FAILED);
        } else if (allSucceeded) {
            finish(WorkflowInstanceStatus.SUCCEEDED);
        } else if (hasBlocked) {
            finish(WorkflowInstanceStatus.BLOCKED);
        } else if (hasRunning) {
            finish(WorkflowInstanceStatus.RUNNING);
        }
        // 不满足任何条件时保持当前状态不变：
        // 条件分支不被选中时，下游节点保持 PENDING 但不可执行，这是合法的终态。
        // 循环死锁的检测推迟到执行器层面（task-3），此处不设置 FAILED。
    }

    private void finish(WorkflowInstanceStatus newStatus) {
        if (isTerminal()) {
            return;
        }
        this.status = newStatus;
        this.finishedAt = LocalDateTime.now();
        markUpdated(operatorId);
    }

    /**
     * 判断实例是否处于终态（已成功、已失败或已取消）。
     *
     * @return 是否终态
     */
    public boolean isTerminal() {
        return status == WorkflowInstanceStatus.SUCCEEDED || status == WorkflowInstanceStatus.FAILED
                || status == WorkflowInstanceStatus.CANCELLED;
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getWorkflowDefinitionId() {
        return workflowDefinitionId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public WorkflowTriggerSource getTriggerSource() {
        return triggerSource;
    }

    public String getOperatorId() {
        return operatorId;
    }

    public WorkflowInstanceStatus getStatus() {
        return status;
    }

    public WorkflowGraph getGraph() {
        return graph;
    }

    public Map<String, WorkflowNodeExecution> getNodeExecutions() {
        return Collections.unmodifiableMap(nodeExecutions);
    }

    public WorkflowNodeExecution getNodeExecution(String nodeKey) {
        return nodeExecutions.get(nodeKey);
    }

    public List<WorkflowNodeExecution> getNodeExecutionList() {
        return new ArrayList<>(nodeExecutions.values());
    }

    /**
     * 工作流上下文快照：已成功节点的输出以「节点 key → 输出」汇总，供下游节点模板与边条件求值。
     *
     * @return 上下文快照（不可变）
     */
    public Map<String, Object> contextSnapshot() {
        Map<String, Object> context = new HashMap<>();
        for (WorkflowNodeExecution execution : nodeExecutions.values()) {
            if (execution.getStatus() == WorkflowNodeExecutionStatus.SUCCEEDED && !execution.getOutput().isEmpty()) {
                context.put(execution.getNodeKey(), execution.getOutput());
            }
        }
        return Collections.unmodifiableMap(context);
    }

    /**
     * 构建四层上下文快照（A 改造核心）。
     *
     * <p>
     * 将实例当前状态投影为 {@code WorkflowContext}：input 来自发起命令、variables 来自跨节点变量、 steps
     * 由各节点执行记录衍生、system 为实例元数据。该上下文是边条件、模板渲染、 Input/Output Mapping 的统一求值根。
     * </p>
     */
    public WorkflowContext buildContext() {
        Map<String, Map<String, Object>> steps = new HashMap<>();
        for (WorkflowNodeExecution execution : nodeExecutions.values()) {
            Map<String, Object> step = new HashMap<>();
            step.put("status", execution.getStatus().name());
            step.put("output", execution.getOutput());
            step.put("error", execution.getError());
            step.put("attempts", execution.getAttempts());
            steps.put(execution.getNodeKey(), step);
        }
        Map<String, Object> system = new HashMap<>();
        system.put("instanceId", id);
        system.put("definitionId", workflowDefinitionId);
        system.put("code", code);
        system.put("name", name);
        system.put("status", status == null ? null : status.name());
        system.put("triggerSource", triggerSource == null ? null : triggerSource.name());
        system.put("operatorId", operatorId);
        system.put("version", version);
        if (startedAt != null) {
            system.put("startedAt", startedAt.toString());
        }
        return new WorkflowContext(input, variables, steps, system);
    }

    /**
     * 追加执行事件。
     */
    public void recordEvent(WorkflowEvent event) {
        events.add(event);
    }

    /**
     * 获取执行事件历史（只读视图）。
     */
    public List<WorkflowEvent> getEvents() {
        return Collections.unmodifiableList(events);
    }

    /**
     * 获取实例入参。
     */
    public Map<String, Object> getInput() {
        return Collections.unmodifiableMap(input);
    }

    /**
     * 设置实例入参（仅创建/重建时调用）。
     */
    public void setInput(Map<String, Object> input) {
        this.input = input == null ? new HashMap<>() : new HashMap<>(input);
    }

    /**
     * 获取跨节点共享变量。
     */
    public Map<String, Object> getVariables() {
        return Collections.unmodifiableMap(variables);
    }

    /**
     * 设置跨节点共享变量（仅重建/Assembler 使用）。
     */
    public void setVariables(Map<String, Object> variables) {
        this.variables = variables == null ? new HashMap<>() : new HashMap<>(variables);
    }

    /**
     * 设置事件列表（仅重建/Assembler 使用）。
     */
    public void setEvents(List<WorkflowEvent> events) {
        this.events = events == null ? new ArrayList<>() : new ArrayList<>(events);
    }

    /**
     * 获取节点的全部流出边（含可选条件表达式），由执行器依据上下文求值决定是否走该边。
     *
     * @param nodeKey
     *        节点标识
     * @return 流出边列表
     */
    public List<com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec> getOutgoingEdges(String nodeKey) {
        return graph.getEdges().stream().filter(edge -> edge.getFrom().equals(nodeKey))
                .collect(java.util.stream.Collectors.toList());
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    /**
     * 实例整体失败（异步执行兜底）。仅用于聚合重建后的基础设施层兜底标记， 将实例置为 FAILED 终态。
     */
    public void failInstance(String error) {
        if (isTerminal()) {
            return;
        }
        this.status = WorkflowInstanceStatus.FAILED;
        this.finishedAt = LocalDateTime.now();
        markUpdated(operatorId);
    }

    // 以下重建用 setter 仅供持久化重构（Assembler）使用。

    public void setId(String id) {
        this.id = id;
    }

    public void setWorkflowDefinitionId(String workflowDefinitionId) {
        this.workflowDefinitionId = workflowDefinitionId;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setTriggerSource(WorkflowTriggerSource triggerSource) {
        this.triggerSource = triggerSource;
    }

    public void setOperatorId(String operatorId) {
        this.operatorId = operatorId;
    }

    public void setStatus(WorkflowInstanceStatus status) {
        this.status = status;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        WorkflowInstance that = (WorkflowInstance) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}