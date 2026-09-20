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
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;

/**
 * 流程图（有向图，允许环）。
 *
 * <p>
 * 本对象承载图的编排信息（节点与边）。图允许出现环——环不需要特殊容器节点， 而是由节点和边自然形成，通过静态分析（Tarjan SCC）识别。
 * 环的合法性由 {@link WorkflowGraphValidator} 在规划期校验。
 * </p>
 */
public class WorkflowGraph implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 单个实例展开后的节点执行总数上限（发布前估算）。 */
    public static final long MAX_EXPANDED_NODE_COUNT = 100_000L;

    /** 单回边 maxIterations 硬上限。 */
    public static final int MAX_ITERATIONS_LIMIT = 10_000;

    private final List<WorkflowNodeSpec> nodes;

    private final List<WorkflowEdgeSpec> edges;

    /**
     * 构造流程图，自动执行基础结构校验（节点唯一性、边端点存在）。 环合法性校验由 {@link WorkflowGraphValidator} 负责。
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
            throw new WorkflowGraphException("图至少需要一个节点");
        }
        this.nodes = List.copyOf(nodes);
        this.edges = edges == null ? List.of() : List.copyOf(edges);
        validateStructure();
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

    /**
     * 估算单实例展开后的节点执行总数（有界结构类型按展开估算，环按最坏情况上界）。 用于发布前拒绝展开量过大的定义。
     *
     * @return 估算的节点执行总数（饱和于 {@link Long#MAX_VALUE}）
     */
    public long estimateExpandedNodeCount() {
        long total = 0;
        for (WorkflowNodeSpec node : nodes) {
            if (node.isBoundedStructure()) {
                // 有界结构：按配置估算展开量
                if (node.getType() == WorkflowNodeType.BOUNDED_FOREACH) {
                    Object items = node.getConfig().get("items");
                    int count = estimateItemsCount(items);
                    total = saturatedAdd(total, count);
                } else if (node.getType() == WorkflowNodeType.BOUNDED_RETRY_LOOP) {
                    Integer maxIterations = readInt(node.getConfig(), "maxIterations");
                    total = saturatedAdd(total, maxIterations == null ? 1 : maxIterations);
                }
            } else {
                total = saturatedAdd(total, 1);
            }
        }
        // 环的最坏情况由 WorkflowGraphValidator 估算，这里不重复计算
        return total;
    }

    private int estimateItemsCount(Object items) {
        if (items instanceof List<?> list) {
            return list.size();
        }
        if (items instanceof String str && str.startsWith("${}")) {
            // 模板表达式，无法静态求值，给一个保守估算
            return 10;
        }
        return 1;
    }

    /**
     * 计算图的最大循环嵌套层级（基于 SCC 检测，无环为 0）。 使用内部 Tarjan 算法避免循环依赖。
     *
     * @return 最大嵌套层级
     */
    public int maxNestingDepth() {
        List<Set<String>> sccs = computeSCCs();
        int count = 0;
        for (Set<String> scc : sccs) {
            if (scc.size() > 1
                    || buildAdjacency().getOrDefault(scc.iterator().next(), Set.of()).contains(scc.iterator().next())) {
                count++;
            }
        }
        return count;
    }

    /** 内部 Tarjan SCC 计算（避免循环依赖）。 */
    private List<Set<String>> computeSCCs() {
        Map<String, Set<String>> adjacency = buildAdjacency();
        Set<String> keys = allNodeKeys();

        Map<String, Integer> index = new HashMap<>();
        Map<String, Integer> lowlink = new HashMap<>();
        Set<String> onStack = new HashSet<>();
        ArrayDeque<String> stack = new ArrayDeque<>();
        List<Set<String>> sccs = new ArrayList<>();
        int[] idx = { 0 };

        for (String v : keys) {
            if (!index.containsKey(v)) {
                strongConnectInternal(v, adjacency, index, lowlink, onStack, stack, sccs, idx);
            }
        }
        return sccs;
    }

    private void strongConnectInternal(String v, Map<String, Set<String>> adjacency, Map<String, Integer> index,
            Map<String, Integer> lowlink, Set<String> onStack, ArrayDeque<String> stack, List<Set<String>> sccs,
            int[] idx) {
        index.put(v, idx[0]);
        lowlink.put(v, idx[0]);
        idx[0]++;
        stack.push(v);
        onStack.add(v);

        for (String w : adjacency.getOrDefault(v, Set.of())) {
            if (!index.containsKey(w)) {
                strongConnectInternal(w, adjacency, index, lowlink, onStack, stack, sccs, idx);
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

    /**
     * 判断图是否包含指定类型的节点。
     *
     * @param type
     *        节点类型
     * @return 是否存在
     */
    public boolean containsNodeType(WorkflowNodeType type) {
        for (WorkflowNodeSpec node : nodes) {
            if (node.getType() == type) {
                return true;
            }
        }
        return false;
    }

    private static Integer readInt(Map<String, Object> config, String key) {
        Object value = config.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static long saturatedAdd(long a, long b) {
        long result = a + b;
        return result < 0 ? Long.MAX_VALUE : result;
    }

    private static long saturatedMultiply(long a, long b) {
        if (a <= 0 || b <= 0) {
            return 0L;
        }
        if (a > Long.MAX_VALUE / b) {
            return Long.MAX_VALUE;
        }
        return a * b;
    }

    private void validateStructure() {
        Set<String> keys = new HashSet<>();
        for (WorkflowNodeSpec node : nodes) {
            if (!keys.add(node.getKey())) {
                throw new WorkflowGraphException("节点标识重复: " + node.getKey());
            }
        }
        for (WorkflowEdgeSpec edge : edges) {
            if (!keys.contains(edge.getFrom())) {
                throw new WorkflowGraphException("边引用了不存在的节点: " + edge.getFrom());
            }
            if (!keys.contains(edge.getTo())) {
                throw new WorkflowGraphException("边引用了不存在的节点: " + edge.getTo());
            }
        }
        // 注意：不再校验无环，环合法性由 WorkflowGraphValidator 负责
    }

    // ========== 供 Validator 使用的公共方法 ==========

    /** 获取邻接表。 */
    public Map<String, Set<String>> buildAdjacency() {
        Map<String, Set<String>> adjacency = new HashMap<>();
        for (WorkflowEdgeSpec edge : edges) {
            adjacency.computeIfAbsent(edge.getFrom(), k -> new HashSet<>()).add(edge.getTo());
        }
        return adjacency;
    }

    /** 获取所有节点 key 集合。 */
    public Set<String> allNodeKeys() {
        Set<String> keys = new HashSet<>();
        for (WorkflowNodeSpec node : nodes) {
            keys.add(node.getKey());
        }
        return keys;
    }

    /** 获取指向指定节点的边。 */
    public List<WorkflowEdgeSpec> edgesInto(String targetKey) {
        List<WorkflowEdgeSpec> result = new ArrayList<>();
        for (WorkflowEdgeSpec edge : edges) {
            if (targetKey.equals(edge.getTo())) {
                result.add(edge);
            }
        }
        return result;
    }

    /** 获取从指定节点出发的边。 */
    public List<WorkflowEdgeSpec> edgesFrom(String sourceKey) {
        List<WorkflowEdgeSpec> result = new ArrayList<>();
        for (WorkflowEdgeSpec edge : edges) {
            if (sourceKey.equals(edge.getFrom())) {
                result.add(edge);
            }
        }
        return result;
    }

    /** 获取 SCC 内部的边。 */
    public List<WorkflowEdgeSpec> internalEdges(Set<String> sccNodes) {
        List<WorkflowEdgeSpec> result = new ArrayList<>();
        for (WorkflowEdgeSpec edge : edges) {
            if (sccNodes.contains(edge.getFrom()) && sccNodes.contains(edge.getTo())) {
                result.add(edge);
            }
        }
        return result;
    }

    /** 获取从 SCC 指向外部的边。 */
    public List<WorkflowEdgeSpec> edgesFromScc(Set<String> sccNodes) {
        List<WorkflowEdgeSpec> result = new ArrayList<>();
        for (WorkflowEdgeSpec edge : edges) {
            if (sccNodes.contains(edge.getFrom()) && !sccNodes.contains(edge.getTo())) {
                result.add(edge);
            }
        }
        return result;
    }

    /** 获取从外部指向 SCC 的边。 */
    public List<WorkflowEdgeSpec> edgesIntoScc(Set<String> sccNodes) {
        List<WorkflowEdgeSpec> result = new ArrayList<>();
        for (WorkflowEdgeSpec edge : edges) {
            if (!sccNodes.contains(edge.getFrom()) && sccNodes.contains(edge.getTo())) {
                result.add(edge);
            }
        }
        return result;
    }
}