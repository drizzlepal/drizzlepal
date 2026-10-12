package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;

/**
 * 执行计划：包含 SCC 识别、环头、回边、loop_control 等静态信息。
 */
class ExecutionPlan {

    final Map<String, Set<String>> adjacency;
    final Map<String, Set<String>> reverseAdjacency;
    final Map<String, LoopInfo> loopInfoByHeader;
    final Map<String, String> nodeToLoopHeader;
    final Set<String> agentIslandNodes;

    ExecutionPlan(Map<String, Set<String>> adjacency, Map<String, Set<String>> reverseAdjacency,
            Map<String, LoopInfo> loopInfoByHeader, Map<String, String> nodeToLoopHeader,
            Set<String> agentIslandNodes) {
        this.adjacency = adjacency;
        this.reverseAdjacency = reverseAdjacency;
        this.loopInfoByHeader = loopInfoByHeader;
        this.nodeToLoopHeader = nodeToLoopHeader;
        this.agentIslandNodes = agentIslandNodes;
    }

    static ExecutionPlan build(WorkflowGraph graph) {
        Map<String, Set<String>> adjacency = new HashMap<>();
        Map<String, Set<String>> reverseAdjacency = new HashMap<>();
        for (WorkflowEdgeSpec edge : graph.getEdges()) {
            adjacency.computeIfAbsent(edge.getFrom(), k -> new HashSet<>()).add(edge.getTo());
            reverseAdjacency.computeIfAbsent(edge.getTo(), k -> new HashSet<>()).add(edge.getFrom());
        }
        for (WorkflowNodeSpec node : graph.getNodes()) {
            adjacency.putIfAbsent(node.getKey(), new HashSet<>());
            reverseAdjacency.putIfAbsent(node.getKey(), new HashSet<>());
        }

        List<Set<String>> sccs = tarjanSCC(adjacency, graph.allNodeKeys());

        Map<String, LoopInfo> loopInfoByHeader = new HashMap<>();
        Map<String, String> nodeToLoopHeader = new HashMap<>();
        for (Set<String> scc : sccs) {
            if (scc.size() == 1
                    && !adjacency.getOrDefault(scc.iterator().next(), Set.of()).contains(scc.iterator().next())) {
                continue;
            }
            String header = findLoopHeader(graph, scc, adjacency, reverseAdjacency);
            LoopInfo loopInfo = new LoopInfo(scc, header, graph);
            loopInfoByHeader.put(header, loopInfo);
            for (String nodeKey : scc) {
                nodeToLoopHeader.put(nodeKey, header);
            }
        }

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
