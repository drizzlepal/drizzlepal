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
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowNodeExecution;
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

    /**
     * 创建新实例（工厂方法）。
     */
    public static WorkflowInstance create(String workflowDefinitionId, String code, String name,
            WorkflowTriggerSource triggerSource, String operatorId, WorkflowGraph graph) {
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

    /**
     * 获取入口节点（入度为 0）。
     */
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
     * 判断节点是否可以执行（所有上游均已成功）。
     */
    public boolean canExecuteNode(String nodeKey) {
        var execution = nodeExecutions.get(nodeKey);
        if (execution == null) {
            return false;
        }
        if (execution.getStatus() != WorkflowNodeExecutionStatus.PENDING) {
            return false;
        }
        // 检查所有上游是否成功
        return getPrevNodeKeys(nodeKey).stream().allMatch(prevKey -> {
            var prevExec = nodeExecutions.get(prevKey);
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