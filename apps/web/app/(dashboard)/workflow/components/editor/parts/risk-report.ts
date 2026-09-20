"use client";

/**
 * 前端侧风险报告：基于 DFS 环检测与回边 loop_control 配置，
 * 在编辑器侧给出与后端 WorkflowGraphValidator 三级分类近似的风险摘要。
 */
import type { WorkflowGraph } from "@workspace/domains-workflow/domain";
import { findCycleNodes } from "./graph-transforms";
import type { LoopVerdict } from "../../../lib/workflow-types";

export interface RiskReport {
  cycleNodes: Set<string>;
  loopCount: number;
  /** 缺少 loop_control 的回边数（0 = 无风险） */
  uncontrolledBackEdges: number;
  verdict: LoopVerdict | null;
  worstCaseWallClockSeconds: number | null;
}

/** 判定某环的风险等级（近似后端 verdict） */
function classifyLoop(graph: WorkflowGraph, cycleNodes: Set<string>): LoopVerdict {
  const backEdges = graph.edges.filter(
    (e) => cycleNodes.has(e.from) && cycleNodes.has(e.to),
  );
  // 所有参与环的边都有 loop_control 且 maxIterations/maxWallClock 至少其一有值 → 确定性有界
  const controlled = backEdges.filter(
    (e) => e.loopControl && (e.loopControl.maxIterations != null || e.loopControl.maxWallClockSeconds != null),
  );
  const allControlled = backEdges.length > 0 && controlled.length === backEdges.length;
  if (!allControlled) return "engineering_bounded_nondeterministic";

  const hasTimeBound = backEdges.every((e) => e.loopControl!.maxWallClockSeconds != null);
  return hasTimeBound ? "provably_terminating" : "engineering_bounded_deterministic";
}

export function analyzeRisk(graph: WorkflowGraph): RiskReport {
  const cycleNodes = findCycleNodes(graph);
  if (cycleNodes.size === 0) {
    return { cycleNodes, loopCount: 0, uncontrolledBackEdges: 0, verdict: null, worstCaseWallClockSeconds: null };
  }

  const backEdges = graph.edges.filter(
    (e) => cycleNodes.has(e.from) && cycleNodes.has(e.to),
  );
  const uncontrolledBackEdges = backEdges.filter(
    (e) => !e.loopControl || (e.loopControl.maxIterations == null && e.loopControl.maxWallClockSeconds == null),
  ).length;

  let worstCase: number | null = null;
  for (const e of backEdges) {
    const lc = e.loopControl;
    if (!lc) continue;
    // 保守估算：maxIterations × 节点超时（无超时则按 pollInterval 或 60s 默认）
    if (lc.maxIterations != null) {
      const perIteration = lc.maxWallClockSeconds ?? lc.pollIntervalSeconds ?? 60;
      worstCase = Math.max(worstCase ?? 0, lc.maxIterations * perIteration);
    } else if (lc.maxWallClockSeconds != null) {
      worstCase = Math.max(worstCase ?? 0, lc.maxWallClockSeconds);
    }
  }

  return {
    cycleNodes,
    loopCount: backEdges.length,
    uncontrolledBackEdges,
    verdict: classifyLoop(graph, cycleNodes),
    worstCaseWallClockSeconds: worstCase,
  };
}

export const VERDICT_META: Record<
  LoopVerdict,
  { label: string; className: string }
> = {
  provably_terminating: { label: "可证明终止", className: "text-emerald-600 dark:text-emerald-400" },
  engineering_bounded_deterministic: { label: "工程有界（确定性）", className: "text-amber-600 dark:text-amber-400" },
  engineering_bounded_nondeterministic: { label: "工程有界（非确定性）", className: "text-red-600 dark:text-red-400" },
};
