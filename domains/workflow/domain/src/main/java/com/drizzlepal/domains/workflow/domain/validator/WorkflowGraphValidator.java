package com.drizzlepal.domains.workflow.domain.validator;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;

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
public final class WorkflowGraphValidator {

    private WorkflowGraphValidator() {}

    /**
     * 校验结果。
     */
    public record ValidationResult(boolean valid, List<String> errors, List<DetectedLoop> detectedLoops,
            List<String> standaloneIslands, Verdict verdict, long worstCaseWallClockSeconds) {
        public static ValidationResult invalid(List<String> errors) {
            return new ValidationResult(false, errors, List.of(), List.of(),
                    Verdict.ENGINEERING_BOUNDED_NONDETERMINISTIC, 0);
        }

        public static ValidationResult valid(List<DetectedLoop> loops, List<String> standaloneIslands, Verdict verdict,
                long worstCaseWallClock) {
            return new ValidationResult(true, List.of(), loops, standaloneIslands, verdict, worstCaseWallClock);
        }
    }

    /**
     * 检测到的环信息。
     */
    public record DetectedLoop(String header, List<String> nodes, List<String> exitEdges,
            WorkflowEdgeSpec.LoopControl loopControl, List<String> nestedIslands) {}

    /**
     * 终止性判定结果。
     */
    public enum Verdict {
        /** 静态可证明终止。 */
        PROVABLY_TERMINATING,
        /** 上界由配置确定性保证。 */
        ENGINEERING_BOUNDED_DETERMINISTIC,
        /** 上界依赖外部行为，非确定性。 */
        ENGINEERING_BOUNDED_NONDETERMINISTIC
    }

    /**
     * 校验工作流图，产出完整的静态分析报告。
     *
     * @param graph
     *        工作流图
     * @return 校验结果
     */
    public static ValidationResult validate(WorkflowGraph graph) {
        List<String> errors = new ArrayList<>();

        // 基础结构校验（节点唯一性、边端点存在）已在 WorkflowGraph 构造器中完成

        // Tarjan SCC 检测
        List<Set<String>> sccs = tarjanSCC(graph);
        List<DetectedLoop> detectedLoops = new ArrayList<>();
        Set<String> allNodesInLoops = new HashSet<>();

        for (Set<String> scc : sccs) {
            if (scc.size() == 1 && !graph.buildAdjacency().getOrDefault(scc.iterator().next(), Set.of())
                    .contains(scc.iterator().next())) {
                continue; // 单节点且无自环，不是环
            }

            // 校验该 SCC（环）
            ValidationResult loopResult = validateSCC(graph, scc);
            if (!loopResult.valid()) {
                errors.addAll(loopResult.errors());
                continue;
            }

            // 收集环信息
            String header = findLoopHeader(graph, scc);
            List<String> exitEdges = graph.edgesFromScc(scc).stream().map(e -> e.getFrom() + "->" + e.getTo()).toList();
            WorkflowEdgeSpec.LoopControl loopControl = findBackEdgeLoopControl(graph, scc, header);
            List<String> nestedIslands = findNestedAgentIslands(graph, scc);

            detectedLoops.add(new DetectedLoop(header, new ArrayList<>(scc), exitEdges, loopControl, nestedIslands));
            allNodesInLoops.addAll(scc);
        }

        // 独立孤岛（不在任何环中的 AGENT_ISLAND 节点）
        List<String> standaloneIslands = new ArrayList<>();
        for (WorkflowNodeSpec node : graph.getNodes()) {
            if (node.isAgentIsland() && !allNodesInLoops.contains(node.getKey())) {
                standaloneIslands.add(node.getKey());
            }
        }

        // 判定总体风险等级
        boolean hasNonDeterministicLoop = detectedLoops.stream().anyMatch(l -> !l.nestedIslands().isEmpty());
        boolean hasStandaloneIsland = !standaloneIslands.isEmpty();

        Verdict verdict;
        if (!hasNonDeterministicLoop && !hasStandaloneIsland) {
            if (detectedLoops.isEmpty()) {
                verdict = Verdict.PROVABLY_TERMINATING;
            } else {
                verdict = Verdict.ENGINEERING_BOUNDED_DETERMINISTIC;
            }
        } else {
            verdict = Verdict.ENGINEERING_BOUNDED_NONDETERMINISTIC;
        }

        // 最坏情况耗时估算
        long worstCaseWallClock = computeWorstCaseWallClock(graph, detectedLoops, standaloneIslands);

        if (!errors.isEmpty()) {
            return ValidationResult.invalid(errors);
        }

        return ValidationResult.valid(detectedLoops, standaloneIslands, verdict, worstCaseWallClock);
    }

    /**
     * 仅校验图合法性（抛出异常模式，用于发布前拦截）。
     */
    public static void validateOrThrow(WorkflowGraph graph) {
        ValidationResult result = validate(graph);
        if (!result.valid()) {
            throw new WorkflowGraphException("工作流图校验失败: " + String.join("; ", result.errors()));
        }
    }

    // ========== SCC 检测 (Tarjan) ==========

    private static List<Set<String>> tarjanSCC(WorkflowGraph graph) {
        Map<String, Set<String>> adjacency = graph.buildAdjacency();
        Set<String> keys = graph.allNodeKeys();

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

    // ========== 单个 SCC 校验 ==========

    private static ValidationResult validateSCC(WorkflowGraph graph, Set<String> scc) {
        List<String> errors = new ArrayList<>();

        // 约束 4：可归约性——外部指向该 SCC 的边必须全部落在同一个节点（环头）上
        List<WorkflowEdgeSpec> externalEntries = graph.edgesIntoScc(scc);
        Set<String> entryTargets = new HashSet<>();
        for (WorkflowEdgeSpec edge : externalEntries) {
            entryTargets.add(edge.getTo());
        }
        if (entryTargets.size() > 1) {
            errors.add("环 " + scc + " 存在多个外部入口 " + entryTargets + "，属于不可归约控制流，不支持");
            return ValidationResult.invalid(errors);
        }

        // 约束 1：必须有出口边
        List<WorkflowEdgeSpec> exitEdges = graph.edgesFromScc(scc);
        if (exitEdges.isEmpty()) {
            errors.add("环 " + scc + " 没有任何一条指向外部的边，是无法退出的死循环");
            return ValidationResult.invalid(errors);
        }

        // 约束 3：必须有带 loop_control 的回边（指向环头）
        String header = entryTargets.isEmpty() ? findLoopHeaderCandidate(scc, graph) : entryTargets.iterator().next();
        List<WorkflowEdgeSpec> internalEdges = graph.internalEdges(scc);
        List<WorkflowEdgeSpec> backEdges = internalEdges.stream()
                .filter(e -> header.equals(e.getTo()) && e.isBackEdge()).toList();

        if (backEdges.isEmpty()) {
            errors.add("环 " + scc + " 缺少带 loop_control 的回边兜底（需指向环头 " + header + "）");
            return ValidationResult.invalid(errors);
        }

        // 校验 loop_control 参数合法性
        for (WorkflowEdgeSpec backEdge : backEdges) {
            WorkflowEdgeSpec.LoopControl lc = backEdge.getLoopControl();
            if (lc.maxIterations() != null && lc.maxIterations() > WorkflowGraph.MAX_ITERATIONS_LIMIT) {
                errors.add("回边 " + backEdge.getFrom() + "->" + backEdge.getTo() + " maxIterations 超过上限 "
                        + WorkflowGraph.MAX_ITERATIONS_LIMIT);
            }
        }

        // 递归检测 SCC 内是否含 agent_island（含嵌套）
        List<String> nestedIslands = findNestedAgentIslands(graph, scc);
        if (!nestedIslands.isEmpty()) {
            // 环内含 agent_island：复合成本校验
            // 简化：实际应读取各 island 的 constraints.maxCostUsd
            // 这里简化：实际应读取各 island 的 constraints.maxCostUsd
            // 暂只做存在性校验
        }

        return ValidationResult.valid(List.of(), List.of(), Verdict.ENGINEERING_BOUNDED_DETERMINISTIC, 0);
    }

    private static String findLoopHeader(WorkflowGraph graph, Set<String> scc) {
        List<WorkflowEdgeSpec> externalEntries = graph.edgesIntoScc(scc);
        if (!externalEntries.isEmpty()) {
            return externalEntries.get(0).getTo();
        }
        return findLoopHeaderCandidate(scc, graph);
    }

    private static String findLoopHeaderCandidate(Set<String> scc, WorkflowGraph graph) {
        // 无外部入口时，取 SCC 中入度最小的节点作为环头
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

    private static WorkflowEdgeSpec.LoopControl findBackEdgeLoopControl(WorkflowGraph graph, Set<String> scc,
            String header) {
        List<WorkflowEdgeSpec> internalEdges = graph.internalEdges(scc);
        for (WorkflowEdgeSpec edge : internalEdges) {
            if (header.equals(edge.getTo()) && edge.isBackEdge()) {
                return edge.getLoopControl();
            }
        }
        return null;
    }

    // ========== 递归查找 agent_island（含嵌套） ==========

    private static List<String> findNestedAgentIslands(WorkflowGraph graph, Set<String> sccNodes) {
        List<String> islands = new ArrayList<>();
        for (String nodeKey : sccNodes) {
            WorkflowNodeSpec node = graph.nodeIndex().get(nodeKey);
            if (node != null) {
                if (node.isAgentIsland()) {
                    islands.add(nodeKey);
                }
                // 注意：新模型中不再有 body 字段，嵌套结构通过子图节点类型表达
                // 如果未来支持嵌套子图，这里需要递归
            }
        }
        return islands;
    }

    // ========== 最坏情况耗时估算 ==========

    private static long computeWorstCaseWallClock(WorkflowGraph graph, List<DetectedLoop> loops,
            List<String> standaloneIslands) {
        long total = 0;

        // 非环、非孤岛的静态节点超时总和（串行估算）
        Set<String> nodesInLoops = new HashSet<>();
        for (DetectedLoop loop : loops) {
            nodesInLoops.addAll(loop.nodes());
        }
        Set<String> islandNodes = new HashSet<>(standaloneIslands);

        for (WorkflowNodeSpec node : graph.getNodes()) {
            String key = node.getKey();
            if (nodesInLoops.contains(key) || islandNodes.contains(key)) {
                continue;
            }
            Integer timeout = readTimeout(node);
            if (timeout != null) {
                total += timeout;
            }
        }

        // 确定性环：按回边 max_wall_clock_seconds 累加
        for (DetectedLoop loop : loops) {
            if (loop.nestedIslands().isEmpty()) {
                WorkflowEdgeSpec.LoopControl lc = loop.loopControl();
                if (lc != null && lc.maxWallClockSeconds() != null) {
                    total += lc.maxWallClockSeconds();
                }
            }
        }

        // 非确定性环：回边 maxIterations × (环内岛屿 timeout 之和 + poll_interval)
        for (DetectedLoop loop : loops) {
            if (!loop.nestedIslands().isEmpty()) {
                WorkflowEdgeSpec.LoopControl lc = loop.loopControl();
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

    private static Integer readTimeout(WorkflowNodeSpec node) {
        Object timeout = node.getConfig().get("timeoutSeconds");
        if (timeout instanceof Number n) {
            return n.intValue();
        }
        if (timeout instanceof String s && !s.isBlank()) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    /**
     * 计算最大嵌套层级（基于 SCC 树结构）。
     */
    public static int computeMaxNestingDepth(WorkflowGraph graph) {
        List<Set<String>> sccs = tarjanSCC(graph);
        if (sccs.isEmpty()) {
            return 0;
        }

        // 简化：每个非平凡 SCC 算一层，未来可按 SCC 包含关系计算真正嵌套深度
        int count = 0;
        for (Set<String> scc : sccs) {
            if (scc.size() > 1 || graph.buildAdjacency().getOrDefault(scc.iterator().next(), Set.of())
                    .contains(scc.iterator().next())) {
                count++;
            }
        }
        return count;
    }
}