package com.drizzlepal.domains.workflow.domain.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.common.domain.service.AbstractDomainService;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.enums.Verdict;
import com.drizzlepal.domains.workflow.domain.model.valueobject.DetectedLoop;
import com.drizzlepal.domains.workflow.domain.model.valueobject.ValidationResult;

/**
 * 工作流图静态分析器（规划期校验）。
 *
 * <p>
 * 使用 Tarjan 算法识别强连通分量（SCC），对每个非平凡 SCC（环）进行合法性校验， 并产出三级终止性风险分类：
 * <ul>
 * <li><b>provably_terminating</b>：无环、无独立 agent_island，数学上保证终止</li>
 * <li><b>engineering_bounded_deterministic</b>：有环但环内无 agent_island，回边
 * loop_control 给出工程上界</li>
 * <li><b>engineering_bounded_nondeterministic</b>：含 agent_island 的环，或独立
 * agent_island，风险最高</li>
 * </ul>
 * </p>
 */

/**
 * 工作流图静态分析器（规划期校验）。
 *
 * <p>
 * 使用 Tarjan 算法识别强连通分量（SCC），对每个非平凡 SCC（环）进行合法性校验， 并产出三级终止性风险分类：
 * <ul>
 * <li><b>provably_terminating</b>：无环、无独立 agent_island，数学上保证终止</li>
 * <li><b>engineering_bounded_deterministic</b>：有环但环内无 agent_island，回边
 * loop_control 给出工程上界</li>
 * <li><b>engineering_bounded_nondeterministic</b>：含 agent_island 的环，或独立
 * agent_island，风险最高</li>
 * </ul>
 * </p>
 *
 * <p>
 * 无状态领域服务，线程安全。
 * </p>
 */
public class WorkflowGraphValidator extends AbstractDomainService {

    /**
     * 校验工作流图，产出完整的静态分析报告。
     *
     * @param graph 工作流图
     * @return 校验结果
     */
    public ValidationResult validate(WorkflowGraph graph) {
        // 基础结构校验（节点唯一性、边端点存在）已在 WorkflowGraph 构造器中完成
        Map<String, Set<String>> adjacency = graph.buildAdjacency();
        List<Set<String>> sccs = tarjanScc(graph, adjacency);

        List<String> errors = new ArrayList<>();
        List<DetectedLoop> detectedLoops = new ArrayList<>();
        Set<String> allNodesInLoops = new HashSet<>();

        for (Set<String> scc : sccs) {
            if (!isNonTrivial(scc, adjacency)) {
                continue;
            }

            List<String> sccErrors = validateScc(graph, scc);
            if (!sccErrors.isEmpty()) {
                errors.addAll(sccErrors);
                continue;
            }

            String header = findLoopHeader(graph, scc);
            List<String> exitEdges = graph.edgesFromScc(scc).stream().map(e -> e.getFrom() + "->" + e.getTo()).toList();
            WorkflowEdgeSpec.LoopControl loopControl = findBackEdgeLoopControl(graph, scc, header);
            List<String> nestedIslands = findNestedAgentIslands(graph, scc);

            detectedLoops.add(new DetectedLoop(header, new ArrayList<>(scc), exitEdges, loopControl, nestedIslands));
            allNodesInLoops.addAll(scc);
        }

        if (!errors.isEmpty()) {
            return ValidationResult.invalid(errors);
        }

        // 独立孤岛（不在任何环中的 AGENT_ISLAND 节点）
        List<String> standaloneIslands = new ArrayList<>();
        for (WorkflowNodeSpec node : graph.getNodes()) {
            if (node.isAgentIsland() && !allNodesInLoops.contains(node.getKey())) {
                standaloneIslands.add(node.getKey());
            }
        }

        Verdict verdict = judgeVerdict(detectedLoops, standaloneIslands);
        long worstCaseWallClock = computeWorstCaseWallClock(graph, detectedLoops, standaloneIslands);

        return ValidationResult.valid(detectedLoops, standaloneIslands, verdict, worstCaseWallClock);
    }

    /**
     * 仅校验图合法性（抛出异常模式，用于发布前拦截）。
     */
    public void validateOrThrow(WorkflowGraph graph) {
        ValidationResult result = validate(graph);
        if (!result.valid()) {
            throw new WorkflowGraphException("工作流图校验失败: " + String.join("; ", result.errors()));
        }
    }

    /**
     * 计算最大嵌套层级（基于 SCC 树结构）。 简化：每个非平凡 SCC 算一层，未来可按 SCC 包含关系计算真正嵌套深度。
     */
    public int computeMaxNestingDepth(WorkflowGraph graph) {
        Map<String, Set<String>> adjacency = graph.buildAdjacency();
        int count = 0;
        for (Set<String> scc : tarjanScc(graph, adjacency)) {
            if (isNonTrivial(scc, adjacency)) {
                count++;
            }
        }
        return count;
    }

    // ========== 终止性判定 ==========

    private Verdict judgeVerdict(List<DetectedLoop> loops, List<String> standaloneIslands) {
        boolean hasNonDeterministicLoop = loops.stream().anyMatch(l -> !l.nestedIslands().isEmpty());
        if (hasNonDeterministicLoop || !standaloneIslands.isEmpty()) {
            return Verdict.ENGINEERING_BOUNDED_NONDETERMINISTIC;
        }
        return loops.isEmpty() ? Verdict.PROVABLY_TERMINATING : Verdict.ENGINEERING_BOUNDED_DETERMINISTIC;
    }

    // ========== SCC 检测 (Tarjan) ==========

    /** 多于一个节点，或单节点带自环，才算环。 */
    private boolean isNonTrivial(Set<String> scc, Map<String, Set<String>> adjacency) {
        if (scc.size() > 1) {
            return true;
        }
        String only = scc.iterator().next();
        return adjacency.getOrDefault(only, Set.of()).contains(only);
    }

    private List<Set<String>> tarjanScc(WorkflowGraph graph, Map<String, Set<String>> adjacency) {
        Map<String, Integer> index = new HashMap<>();
        Map<String, Integer> lowlink = new HashMap<>();
        Set<String> onStack = new HashSet<>();
        ArrayDeque<String> stack = new ArrayDeque<>();
        List<Set<String>> sccs = new ArrayList<>();
        int[] idx = { 0 };

        for (String v : graph.allNodeKeys()) {
            if (!index.containsKey(v)) {
                strongConnect(v, adjacency, index, lowlink, onStack, stack, sccs, idx);
            }
        }
        return sccs;
    }

    private void strongConnect(String v, Map<String, Set<String>> adjacency, Map<String, Integer> index,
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

    // ========== 单个 SCC 校验 ==========

    /**
     * @return 错误列表，空表示该环合法
     */
    private List<String> validateScc(WorkflowGraph graph, Set<String> scc) {
        // 约束 4：可归约性——外部指向该 SCC 的边必须全部落在同一个节点（环头）上
        Set<String> entryTargets = new HashSet<>();
        for (WorkflowEdgeSpec edge : graph.edgesIntoScc(scc)) {
            entryTargets.add(edge.getTo());
        }
        if (entryTargets.size() > 1) {
            return List.of("环 " + scc + " 存在多个外部入口 " + entryTargets + "，属于不可归约控制流，不支持");
        }

        // 约束 1：必须有出口边
        if (graph.edgesFromScc(scc).isEmpty()) {
            return List.of("环 " + scc + " 没有任何一条指向外部的边，是无法退出的死循环");
        }

        // 约束 3：必须有带 loop_control 的回边（指向环头）
        String header = entryTargets.isEmpty() ? findLoopHeaderCandidate(scc, graph) : entryTargets.iterator().next();
        List<WorkflowEdgeSpec> backEdges = graph.internalEdges(scc).stream()
                .filter(e -> header.equals(e.getTo()) && e.isBackEdge()).toList();
        if (backEdges.isEmpty()) {
            return List.of("环 " + scc + " 缺少带 loop_control 的回边兜底（需指向环头 " + header + "）");
        }

        // 校验 loop_control 参数合法性
        List<String> errors = new ArrayList<>();
        for (WorkflowEdgeSpec backEdge : backEdges) {
            WorkflowEdgeSpec.LoopControl lc = backEdge.getLoopControl();
            if (lc.maxIterations() != null && lc.maxIterations() > WorkflowGraph.MAX_ITERATIONS_LIMIT) {
                errors.add("回边 " + backEdge.getFrom() + "->" + backEdge.getTo() + " maxIterations 超过上限 "
                        + WorkflowGraph.MAX_ITERATIONS_LIMIT);
            }
        }

        // TODO: 环内含 agent_island 时的复合成本校验（读取各 island 的 constraints.maxCostUsd），目前仅做存在性识别
        return errors;
    }

    private String findLoopHeader(WorkflowGraph graph, Set<String> scc) {
        List<WorkflowEdgeSpec> externalEntries = graph.edgesIntoScc(scc);
        if (!externalEntries.isEmpty()) {
            return externalEntries.get(0).getTo();
        }
        return findLoopHeaderCandidate(scc, graph);
    }

    /** 无外部入口时，取 SCC 中入度最小的节点作为环头。 */
    private String findLoopHeaderCandidate(Set<String> scc, WorkflowGraph graph) {
        Map<String, Integer> inDegree = new HashMap<>();
        for (String node : scc) {
            inDegree.put(node, 0);
        }
        for (WorkflowEdgeSpec edge : graph.internalEdges(scc)) {
            inDegree.merge(edge.getTo(), 1, Integer::sum);
        }
        return inDegree.entrySet().stream().min(Map.Entry.comparingByValue()).map(Map.Entry::getKey)
                .orElse(scc.iterator().next());
    }

    private WorkflowEdgeSpec.LoopControl findBackEdgeLoopControl(WorkflowGraph graph, Set<String> scc, String header) {
        for (WorkflowEdgeSpec edge : graph.internalEdges(scc)) {
            if (header.equals(edge.getTo()) && edge.isBackEdge()) {
                return edge.getLoopControl();
            }
        }
        return null;
    }

    // ========== 查找 agent_island ==========

    private List<String> findNestedAgentIslands(WorkflowGraph graph, Set<String> sccNodes) {
        List<String> islands = new ArrayList<>();
        for (String nodeKey : sccNodes) {
            WorkflowNodeSpec node = graph.nodeIndex().get(nodeKey);
            // 新模型中不再有 body 字段；若未来支持嵌套子图，这里需要递归
            if (node != null && node.isAgentIsland()) {
                islands.add(nodeKey);
            }
        }
        return islands;
    }

    // ========== 最坏情况耗时估算 ==========

    private long computeWorstCaseWallClock(WorkflowGraph graph, List<DetectedLoop> loops,
            List<String> standaloneIslands) {
        long total = 0;

        Set<String> nodesInLoops = new HashSet<>();
        for (DetectedLoop loop : loops) {
            nodesInLoops.addAll(loop.nodes());
        }
        Set<String> islandNodes = new HashSet<>(standaloneIslands);

        // 非环、非孤岛的静态节点超时总和（串行估算）
        for (WorkflowNodeSpec node : graph.getNodes()) {
            if (nodesInLoops.contains(node.getKey()) || islandNodes.contains(node.getKey())) {
                continue;
            }
            Integer timeout = readTimeout(node);
            if (timeout != null) {
                total += timeout;
            }
        }

        for (DetectedLoop loop : loops) {
            WorkflowEdgeSpec.LoopControl lc = loop.loopControl();
            if (lc == null) {
                continue;
            }
            if (loop.nestedIslands().isEmpty()) {
                // 确定性环：按回边 max_wall_clock_seconds 累加
                if (lc.maxWallClockSeconds() != null) {
                    total += lc.maxWallClockSeconds();
                }
            } else {
                // 非确定性环：maxIterations × (环内岛屿 timeout 之和 + poll_interval)
                int maxIter = lc.maxIterations() != null ? lc.maxIterations() : 1;
                int pollInterval = lc.pollIntervalSeconds() != null ? lc.pollIntervalSeconds() : 0;
                long islandTimeoutSum = 0;
                for (String islandKey : loop.nestedIslands()) {
                    WorkflowNodeSpec islandNode = graph.nodeIndex().get(islandKey);
                    if (islandNode != null) {
                        Integer timeout = readTimeout(islandNode);
                        if (timeout != null) {
                            islandTimeoutSum += timeout;
                        }
                    }
                }
                total += (long) maxIter * (islandTimeoutSum + pollInterval);
            }
        }

        // 独立孤岛
        for (String islandKey : standaloneIslands) {
            WorkflowNodeSpec node = graph.nodeIndex().get(islandKey);
            if (node != null) {
                Integer timeout = readTimeout(node);
                if (timeout != null) {
                    total += timeout;
                }
            }
        }

        return total;
    }

    private Integer readTimeout(WorkflowNodeSpec node) {
        Object timeout = node.getConfig().get("timeoutSeconds");
        if (timeout instanceof Number n) {
            return n.intValue();
        }
        if (timeout instanceof String s && !s.isBlank()) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                // 非法数值按未配置处理
            }
        }
        return null;
    }
}
