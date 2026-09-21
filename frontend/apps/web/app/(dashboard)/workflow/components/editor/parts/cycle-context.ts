"use client";

/**
 * 环高亮上下文：把当前图中的环节点集合（SCC/DFS 检测结果）传给画布节点卡片，
 * 使环节点获得视觉区分（琥珀色描边 + 回环徽标）。
 */
import { createContext } from "react";

export const CycleHighlightContext = createContext<Set<string>>(new Set());
