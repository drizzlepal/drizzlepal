package com.drizzlepal.domains.workflow.domain.model;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 流程图（有向无环图 DAG）。
 *
 * <p>
 * 本对象只承载图的编排信息（节点与边），并负责图结构校验（节点唯一性、边端点存在、无环）。 图的真正执行由 Python 工作流引擎完成，Java
 * 侧仅将其以 JSON 快照交给引擎。
 * </p>
 */
public class WorkflowGraph implements Serializable {

    private static final long serialVersionUID = 1L;

    private final List<WorkflowNodeSpec> nodes;

    private final List<WorkflowEdgeSpec> edges;

    /**
     * 构造流程图（DAG），自动执行图结构校验。
     *
     * @param nodes
     *        节点列表，不能为空
     * @param edges
     *        边列表，可为 null（视为无边）
     */
    @JsonCreator
    public WorkflowGraph(@JsonProperty("nodes") List<WorkflowNodeSpec> nodes,
            @JsonProperty("edges") List<WorkflowEdgeSpec> edges) {
        if (nodes == null || nodes.isEmpty()) {
            throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException("图至少需要一个节点");
        }
        this.nodes = List.copyOf(nodes);
        this.edges = edges == null ? List.of() : List.copyOf(edges);
        validate();
    }

    public List<WorkflowNodeSpec> getNodes() {
        return nodes;
    }

    public List<WorkflowEdgeSpec> getEdges() {
        return edges;
    }

    /** 按节点 key 建立索引。 */
    public Map<String, WorkflowNodeSpec> nodeIndex() {
        Map<String, WorkflowNodeSpec> index = new LinkedHashMap<>();
        for (WorkflowNodeSpec node : nodes) {
            index.put(node.getKey(), node);
        }
        return index;
    }

    /** 入度为 0 的入口节点 key 集合。 */
    public Set<String> entryKeys() {
        Set<String> targets = new HashSet<>();
        for (WorkflowEdgeSpec edge : edges) {
            targets.add(edge.getTo());
        }
        Set<String> entries = new LinkedHashSet<>();
        for (WorkflowNodeSpec node : nodes) {
            if (!targets.contains(node.getKey())) {
                entries.add(node.getKey());
            }
        }
        return entries;
    }

    private void validate() {
        Set<String> keys = new HashSet<>();
        for (WorkflowNodeSpec node : nodes) {
            if (!keys.add(node.getKey())) {
                throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException(
                        "节点标识重复: " + node.getKey());
            }
        }
        Map<String, Set<String>> adjacency = new HashMap<>();
        for (WorkflowEdgeSpec edge : edges) {
            if (!keys.contains(edge.getFrom())) {
                throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException(
                        "边引用了不存在的节点: " + edge.getFrom());
            }
            if (!keys.contains(edge.getTo())) {
                throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException(
                        "边引用了不存在的节点: " + edge.getTo());
            }
            adjacency.computeIfAbsent(edge.getFrom(), key -> new HashSet<>()).add(edge.getTo());
        }
        if (hasCycle(adjacency, keys)) {
            throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException("图存在环，仅支持有向无环图");
        }
    }

    private boolean hasCycle(Map<String, Set<String>> adjacency, Set<String> keys) {
        List<String> order = new ArrayList<>();
        Queue<String> queue = new ArrayDeque<>();
        Map<String, Integer> inDegree = new HashMap<>();
        for (String key : keys) {
            inDegree.put(key, 0);
        }
        for (Set<String> targets : adjacency.values()) {
            for (String target : targets) {
                inDegree.merge(target, 1, Integer::sum);
            }
        }
        for (String key : keys) {
            if (inDegree.get(key) == 0) {
                queue.add(key);
            }
        }
        while (!queue.isEmpty()) {
            String current = queue.poll();
            order.add(current);
            for (String target : adjacency.getOrDefault(current, Set.of())) {
                if (inDegree.merge(target, -1, Integer::sum) == 0) {
                    queue.add(target);
                }
            }
        }
        return order.size() != keys.size();
    }
}