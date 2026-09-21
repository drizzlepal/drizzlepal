"use client";

/**
 * 图的纯变换函数：与 flowgram 编辑器、React 状态无关，只做 WorkflowGraph ↔ WorkflowJSON
 * 的转换、坐标布局（含环感知）与快照提取。供 FlowgramEditor 与 parts 使用。
 */
import type { FreeLayoutPluginContext, WorkflowJSON, WorkflowNodeEntity } from "@flowgram.ai/free-layout-editor";
import type {
  WorkflowGraph,
  WorkflowNodeConfig,
  WorkflowNodeSpec,
  WorkflowNodeType,
} from "@workspace/domains-workflow/domain";
import { emptyConfig, resolveNodeType } from "./node-config-shared";
import type { FlowNodeData } from "./node-card";

export function graphToWorkflowJSON(graph: WorkflowGraph): WorkflowJSON {
  return {
    nodes: graph.nodes.map((spec) => ({
      id: spec.key,
      type: spec.type.toLowerCase(),
      meta: { position: { x: spec.x ?? 0, y: spec.y ?? 0 } },
      data: {
        name: spec.name,
        type: spec.type,
        config: { ...spec.config },
        inputMapping: spec.inputMapping,
        outputMapping: spec.outputMapping,
      },
    })),
    edges: graph.edges
      .filter((e) => e.from && e.to)
      .map((e) => ({
        sourceNodeID: e.from,
        targetNodeID: e.to,
        data: { condition: e.condition } as Record<string, unknown>,
      })),
  };
}

/**
 * 检测环并返回环中的节点
 */
export function findCycleNodes(graph: WorkflowGraph): Set<string> {
  const adjacency = new Map<string, string[]>();
  graph.nodes.forEach((n) => adjacency.set(n.key, []));
  graph.edges.forEach((e) => adjacency.get(e.from)?.push(e.to));

  const visited = new Set<string>();
  const inStack = new Set<string>();
  const cycleNodes = new Set<string>();

  function dfs(node: string, path: string[]): boolean {
    if (inStack.has(node)) {
      // 找到环，记录环中的节点
      const cycleStart = path.indexOf(node);
      if (cycleStart !== -1) {
        for (let i = cycleStart; i < path.length; i++) {
          const nodeKey = path[i];
          if (nodeKey) cycleNodes.add(nodeKey);
        }
      }
      return true;
    }
    if (visited.has(node)) return false;
    visited.add(node);
    inStack.add(node);
    path.push(node);
    
    for (const child of adjacency.get(node) ?? []) {
      if (dfs(child, path)) return true;
    }
    
    path.pop();
    inStack.delete(node);
    return false;
  }

  for (const n of graph.nodes) {
    if (!visited.has(n.key)) {
      dfs(n.key, []);
    }
  }
  return cycleNodes;
}

/**
 * 树结构布局：从左到右，环中的节点上下布局
 */
export function layoutTree(graph: WorkflowGraph): WorkflowGraph {
  const nodeSpacingX = 280;  // 水平间距（列之间）
  const nodeSpacingY = 120;  // 垂直间距（行之间）
  const startX = 150;
  const startY = 200;

  // 检测环中的节点
  const cycleNodes = findCycleNodes(graph);
  const hasCycles = cycleNodes.size > 0;

  // 构建邻接表和入度
  const adjacency = new Map<string, string[]>();
  const inDegree = new Map<string, number>();
  
  graph.nodes.forEach((n) => {
    adjacency.set(n.key, []);
    inDegree.set(n.key, 0);
  });
  
  graph.edges.forEach((e) => {
    adjacency.get(e.from)?.push(e.to);
    inDegree.set(e.to, (inDegree.get(e.to) ?? 0) + 1);
  });

  // 拓扑排序确定层级（忽略环中的边）
  const levels: string[][] = [];
  const visited = new Set<string>();
  let queue: string[] = [];

  // 找到所有入度为0的节点作为第一层
  graph.nodes.forEach((n) => {
    if ((inDegree.get(n.key) ?? 0) === 0 && !cycleNodes.has(n.key)) {
      queue.push(n.key);
    }
  });

  // 如果没有入度为0的节点，取第一个非环节点
  if (queue.length === 0) {
    const firstNonCycle = graph.nodes.find((n) => !cycleNodes.has(n.key));
    if (firstNonCycle) queue.push(firstNonCycle.key);
    else if (graph.nodes[0]) queue.push(graph.nodes[0].key);
  }

  while (queue.length > 0) {
    const currentLevel: string[] = [];
    const nextQueue: string[] = [];
    
    for (const nodeKey of queue) {
      if (visited.has(nodeKey)) continue;
      visited.add(nodeKey);
      currentLevel.push(nodeKey);
      
      // 只处理非环节点的子节点
      if (!cycleNodes.has(nodeKey)) {
        for (const child of adjacency.get(nodeKey) ?? []) {
          if (!visited.has(child) && !cycleNodes.has(child)) {
            nextQueue.push(child);
          }
        }
      }
    }
    
    if (currentLevel.length > 0) {
      levels.push(currentLevel);
    }
    queue = nextQueue;
  }

  // 收集未访问的非环节点
  graph.nodes.forEach((n) => {
    if (!visited.has(n.key) && !cycleNodes.has(n.key)) {
      levels.push([n.key]);
    }
  });

  // 计算每个节点的位置
  const positionMap = new Map<string, { x: number; y: number }>();

  if (hasCycles && cycleNodes.size > 0) {
    // 有环的情况：找到环与树的连接点
    const cycleArray = Array.from(cycleNodes);
    
    // 找到环中与非环节点连接的节点（连接点）
    // 优先找有非环入边的节点（即从树进入环的节点）
    let connectionNode: string | undefined;
    
    // 第一优先级：有非环节点指向的环节点（从树进入环）
    for (const cycleNode of cycleArray) {
      for (const edge of graph.edges) {
        if (edge.to === cycleNode && !cycleNodes.has(edge.from)) {
          connectionNode = cycleNode;
          break;
        }
      }
      if (connectionNode) break;
    }
    
    // 第二优先级：指向非环节点的环节点（从环出来到树）
    if (!connectionNode) {
      for (const cycleNode of cycleArray) {
        for (const edge of graph.edges) {
          if (edge.from === cycleNode && !cycleNodes.has(edge.to)) {
            connectionNode = cycleNode;
            break;
          }
        }
        if (connectionNode) break;
      }
    }
    
    // 第三优先级：取第一个节点
    if (!connectionNode) {
      connectionNode = cycleArray[0];
    }
    
    // 找到连接点在树中的位置
    let connectionLevel = -1;
    let connectionIndex = -1;
    for (let i = 0; i < levels.length; i++) {
      const level = levels[i];
      if (level && connectionNode) {
        const idx = level.indexOf(connectionNode);
        if (idx !== -1) {
          connectionLevel = i;
          connectionIndex = idx;
          break;
        }
      }
    }
    
    // 如果连接点在树中，环中的节点在连接点位置上下布局
    if (connectionLevel >= 0 && connectionNode) {
      const connectionX = startX + connectionLevel * nodeSpacingX;
      const connectionY = startY + connectionIndex * nodeSpacingY;
      const connectionIdx = cycleArray.indexOf(connectionNode);
      
      cycleArray.forEach((nodeKey, index) => {
        positionMap.set(nodeKey, {
          x: connectionX,
          y: connectionY + (index - connectionIdx) * nodeSpacingY,
        });
      });
    } else {
      // 连接点不在树中（孤立的环），在起始位置上下布局
      cycleArray.forEach((nodeKey, index) => {
        positionMap.set(nodeKey, {
          x: startX,
          y: startY + index * nodeSpacingY,
        });
      });
    }

    // 非环节点从左到右排列
    levels.forEach((level, levelIndex) => {
      const nonCycleNodes = level.filter((n) => !cycleNodes.has(n));
      if (nonCycleNodes.length === 0) return;
      
      const levelHeight = (nonCycleNodes.length - 1) * nodeSpacingY;
      const offsetY = startY + (400 - levelHeight) / 2;
      
      nonCycleNodes.forEach((nodeKey, nodeIndex) => {
        if (!positionMap.has(nodeKey)) {
          positionMap.set(nodeKey, {
            x: startX + levelIndex * nodeSpacingX,
            y: offsetY + nodeIndex * nodeSpacingY,
          });
        }
      });
    });
  } else {
    // 无环的情况：从左到右排列
    levels.forEach((level, levelIndex) => {
      const levelHeight = (level.length - 1) * nodeSpacingY;
      const offsetY = startY + (400 - levelHeight) / 2;
      
      level.forEach((nodeKey, nodeIndex) => {
        positionMap.set(nodeKey, {
          x: startX + levelIndex * nodeSpacingX,
          y: offsetY + nodeIndex * nodeSpacingY,
        });
      });
    });
  }

  const newNodes = graph.nodes.map((n) => {
    const pos = positionMap.get(n.key);
    return pos ? { ...n, x: pos.x, y: pos.y } : n;
  });

  return { ...graph, nodes: newNodes };
}

/**
 */
export function layoutGraph(graph: WorkflowGraph): WorkflowGraph {
  if (graph.nodes.length === 0) return graph;

  const centerX = 500;
  const centerY = 400;
  const radiusStep = 150;
  const nodeRadius = 40;

  // 找到中心节点（入度最高的节点，或者第一个节点）
  const inDegree = new Map<string, number>();
  graph.nodes.forEach((n) => inDegree.set(n.key, 0));
  graph.edges.forEach((e) => {
    inDegree.set(e.to, (inDegree.get(e.to) ?? 0) + 1);
  });

  let centerNode = graph.nodes[0]?.key;
  let maxDegree = 0;
  inDegree.forEach((deg, key) => {
    if (deg > maxDegree) {
      maxDegree = deg;
      centerNode = key;
    }
  });

  // BFS 分层
  const adjacency = new Map<string, string[]>();
  graph.nodes.forEach((n) => adjacency.set(n.key, []));
  graph.edges.forEach((e) => adjacency.get(e.from)?.push(e.to));

  const layers: string[][] = [];
  const visited = new Set<string>();
  const firstNode = graph.nodes[0];
  let currentLayer = centerNode ? [centerNode] : (firstNode ? [firstNode.key] : []);

  while (currentLayer.length > 0) {
    layers.push(currentLayer);
    const nextLayer: string[] = [];
    
    for (const nodeKey of currentLayer) {
      visited.add(nodeKey);
      for (const child of adjacency.get(nodeKey) ?? []) {
        if (!visited.has(child)) {
          visited.add(child);
          nextLayer.push(child);
        }
      }
    }
    
    currentLayer = nextLayer;
  }

  // 处理未访问的节点
  graph.nodes.forEach((n) => {
    if (!visited.has(n.key)) {
      layers.push([n.key]);
    }
  });

  // 从中心向外辐射布局
  const positionMap = new Map<string, { x: number; y: number }>();
  
  layers.forEach((layer, layerIndex) => {
    const radius = layerIndex * radiusStep;
    const angleStep = layer.length > 1 ? (2 * Math.PI) / layer.length : 0;
    const startAngle = -Math.PI / 2; // 从顶部开始
    
    layer.forEach((nodeKey, nodeIndex) => {
      const angle = startAngle + nodeIndex * angleStep;
      positionMap.set(nodeKey, {
        x: Math.round(centerX + radius * Math.cos(angle)),
        y: Math.round(centerY + radius * Math.sin(angle)),
      });
    });
  });

  const newNodes = graph.nodes.map((n) => {
    const pos = positionMap.get(n.key);
    return pos ? { ...n, x: pos.x, y: pos.y } : n;
  });

  return { ...graph, nodes: newNodes };
}

/**
 * 自动布局算法：统一使用树结构布局（从左到右）
 */
export function autoLayoutGraph(graph: WorkflowGraph): WorkflowGraph {
  if (graph.nodes.length === 0) return graph;
  if (graph.nodes.length === 1) return graph;

  // 统一使用树结构布局（从左到右，再从上到下）
  return layoutTree(graph);
}

export function workflowJSONToGraph(json: WorkflowJSON): WorkflowGraph {
  const nodeIds = new Set<string>();
  const nodes = (json.nodes ?? [])
    .filter((n) => n && !n.meta?.isContainer)
    .map((n): WorkflowNodeSpec => {
      nodeIds.add(n.id);
      const data = (n.data ?? {}) as Partial<FlowNodeData>;
      const type = data.type ? resolveNodeType(data.type) : resolveNodeType(n.type);
      return {
        key: n.id,
        name: data.name && data.name.trim() ? data.name : n.id,
        type,
        config: data.config ?? emptyConfig(type),
        inputMapping: data.inputMapping,
        outputMapping: data.outputMapping,
        x: Math.round(n.meta?.position?.x ?? 0),
        y: Math.round(n.meta?.position?.y ?? 0),
      };
    });
  const edges = (json.edges ?? [])
    .filter((e) => nodeIds.has(e.sourceNodeID) && nodeIds.has(e.targetNodeID))
    .map((e) => {
      const edgeData = (e.data ?? {}) as { condition?: string };
      return {
        from: e.sourceNodeID,
        to: e.targetNodeID,
        condition: edgeData.condition,
      };
    })
    .filter(
      (e, i, arr) =>
        e.from !== e.to &&
        !arr.slice(0, i).some((prev) => prev.from === e.from && prev.to === e.to),
    );
  return { nodes, edges };
}

/**
 * 从编辑器快照出业务图：
 * 几何（id/坐标/连线）取自 flowgram，业务数据（name/type/config/mapping）取自节点 extInfo。
 *
 * 原因：flowgram 的 document.toJSON() 不会保留 initialData 里的 data，
 * 直接用它当业务数据会把节点名称与配置丢失。
 */
export function snapshotGraphFromEditor(ctx: FreeLayoutPluginContext): WorkflowGraph {
  const geometry = workflowJSONToGraph(ctx.document.toJSON());
  const nodes: WorkflowNodeSpec[] = geometry.nodes.map((g) => {
    const entity = ctx.document.getNode(g.key) as WorkflowNodeEntity | undefined;
    const info = (entity?.getExtInfo() ?? {}) as Partial<FlowNodeData>;
    const type = info.type ? resolveNodeType(info.type) : g.type;
    return {
      key: g.key,
      name: info.name && info.name.trim() ? info.name : g.name,
      type,
      config: info.config ?? g.config ?? emptyConfig(type),
      inputMapping: info.inputMapping ?? g.inputMapping,
      outputMapping: info.outputMapping ?? g.outputMapping,
      x: g.x,
      y: g.y,
    };
  });
  return { nodes, edges: geometry.edges };
}

/** 把业务数据写回节点 extInfo（渲染卡片读取的就是 extInfo）。 */
export function applyExtInfoToNodes(ctx: FreeLayoutPluginContext, nodes: WorkflowNodeSpec[]) {
  nodes.forEach((spec) => {
    const node = ctx.document.getNode(spec.key) as WorkflowNodeEntity | undefined;
    if (!node) return;
    node.updateExtInfo(
      {
        name: spec.name,
        type: spec.type,
        config: spec.config ?? emptyConfig(spec.type),
        inputMapping: spec.inputMapping,
        outputMapping: spec.outputMapping,
      },
      true,
    );
  });
}

