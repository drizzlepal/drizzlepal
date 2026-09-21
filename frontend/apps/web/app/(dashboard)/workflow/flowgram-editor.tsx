"use client";

import * as React from "react";
import {
  type FreeLayoutPluginContext,
  type PlaygroundTools,
  type WorkflowNodeEntity,
} from "@flowgram.ai/free-layout-editor";
import { createEditorPlugins } from "./components/editor/parts/editor-plugins";
import { Button } from "@workspace/ui/components/button";
import type {
  LoopControl,
  WorkflowGraph,
  WorkflowNodeSpec,
  WorkflowNodeType,
} from "@workspace/domains-workflow/domain";
import { EdgeSidebar } from "./components/editor/parts/edge-sidebar";
import { EditorCanvas } from "./components/editor/parts/editor-canvas";
import { analyzeRisk } from "./components/editor/parts/risk-report";
import { InputMappingPanel, OutputMappingPanel } from "./components/editor/mapping-panel";
import { Toolbar } from "./components/editor/parts/toolbar";
import { NodeConfigPanel } from "./components/editor/parts/node-config-panel";
import { emptyConfig, selectNextLabel } from "./components/editor/parts/node-config-shared";
import { type FlowNodeData } from "./components/editor/parts/node-card";
import {
  applyExtInfoToNodes,
  autoLayoutGraph,
  graphToWorkflowJSON,
  snapshotGraphFromEditor,
  workflowJSONToGraph,
} from "./components/editor/parts/graph-transforms";
import "@flowgram.ai/free-layout-editor/index.css";
import "./flowgram-editor.css";

interface Props {
  initialGraph: WorkflowGraph;
  onSave: (graph: WorkflowGraph) => void;
  onCancel: () => void;
  saving?: boolean;
}

export function FlowgramEditor({ initialGraph, onSave, onCancel, saving }: Props) {
  const [initialJSON] = React.useState(() => graphToWorkflowJSON(initialGraph));
  const [graph, setGraph] = React.useState<WorkflowGraph>(initialGraph);
  const [tools, setTools] = React.useState<PlaygroundTools | null>(null);
  const ctxRef = React.useRef<FreeLayoutPluginContext | null>(null);
  const [selectedId, setSelectedId] = React.useState<string | null>(null);
  const [newNodeLabel, setNewNodeLabel] = React.useState("");
  const [showEdgePanel, setShowEdgePanel] = React.useState(false);
  const [showVariablePanel, setShowVariablePanel] = React.useState(false);

  React.useEffect(() => {
    const ctx = ctxRef.current;
    if (!ctx) return;
    const select = ctx.document.selectServices;
    const disposable = select.onSelectionChanged(() => {
      const node = select.activatedNode ?? select.selectedNodes[0];
      setSelectedId(node ? String(node.id) : null);
    });
    return () => disposable.dispose();
  }, []);

  const handleContentChange = React.useCallback(() => {
    const ctx = ctxRef.current;
    if (ctx) setGraph(snapshotGraphFromEditor(ctx));
  }, []);

  const handleReady = React.useCallback((ctx: FreeLayoutPluginContext | null) => {
    if (!ctx) return;
    if (ctxRef.current !== ctx) ctxRef.current = ctx;
  }, []);

  // initialData 在插件 onReady（图层渲染后）才 fromJSON，晚于 ref 挂载；
  // onLoad 在 document.load() 完成后触发，此时 toJSON 才包含初始图。
  //
  // 注意：flowgram 的 toJSON 不保留 initialData.nodes[].data（名称/配置会丢），
  // 因此这里以我们传入的 initialGraph 为业务数据源，仅从画布取几何与连线。
  const handleLoad = React.useCallback(
    (ctx: FreeLayoutPluginContext) => {
      const geometry = workflowJSONToGraph(ctx.document.toJSON());
      const specByKey = new Map(initialGraph.nodes.map((n) => [n.key, n]));

      const nodes: WorkflowNodeSpec[] = geometry.nodes.map((g) => {
        const spec = specByKey.get(g.key);
        return spec ? { ...spec, x: g.x, y: g.y } : g;
      });

      const loaded: WorkflowGraph = { nodes, edges: geometry.edges };
      setGraph(loaded);

      // 把业务数据同步到节点 extInfo（渲染卡片读的是 extInfo）
      applyExtInfoToNodes(ctx, nodes);
    },
    [initialGraph],
  );

  const addNode = React.useCallback(
    (type: WorkflowNodeType) => {
      const ctx = ctxRef.current;
      if (!ctx) return;
      const { document } = ctx;
      const prefix = type === "DELAY" ? "wait" : type === "HTTP" ? "req" : type === "MANUAL" ? "approve" : "agent";
      let i = 1;
      while (document.getNode(`${prefix}${i}`)) i += 1;
      const key = `${prefix}${i}`;
      const label = newNodeLabel.trim() || selectNextLabel(type, i);

      // 使用全局节点计数来计算位置，避免重叠
      const totalNodes = graph.nodes.length;
      const col = totalNodes % 4;
      const row = Math.floor(totalNodes / 4);
      const node = document.createWorkflowNodeByType(
        type.toLowerCase(),
        { x: 40 + col * 250, y: 40 + row * 180 },
        { id: key, data: { name: label, type, config: emptyConfig(type) } },
      );
      // 显式写入 extInfo：createWorkflowNodeByType 的 data 不保证进入 extInfo，
      // 而配置面板/节点卡片读的是 extInfo，缺失会渲染成默认类型并报错。
      (node as WorkflowNodeEntity).updateExtInfo(
        { name: label, type, config: emptyConfig(type) },
        true,
      );
      document.selectServices.selectNode(node);
      setSelectedId(node.id);
      setNewNodeLabel("");
    },
    [newNodeLabel, graph.nodes.length],
  );

  const selectedNode = React.useMemo(() => {
    if (!selectedId) return null;
    const node = ctxRef.current?.document.getNode(selectedId);
    return node ? (node as WorkflowNodeEntity) : null;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedId, graph]);

  const patchSelectedData = React.useCallback(
    (patch: Partial<FlowNodeData> | ((data: FlowNodeData) => FlowNodeData)) => {
      const node = ctxRef.current?.document.getNode(selectedId ?? "");
      if (!node) return;
      const entity = node as WorkflowNodeEntity;
      const current = (entity.getExtInfo() ?? {}) as FlowNodeData;
      const next = typeof patch === "function" ? patch(current) : { ...current, ...patch };
      entity.updateExtInfo({ ...next, config: { ...next.config } }, true);
    },
    [selectedId],
  );

  const removeSelected = React.useCallback(() => {
    const node = ctxRef.current?.document.getNode(selectedId ?? "");
    if (!node) return;
    (node as WorkflowNodeEntity).dispose();
    setSelectedId(null);
  }, [selectedId]);

  const risk = React.useMemo(() => analyzeRisk(graph), [graph]);

  const handleSave = React.useCallback(() => {
    const ctx = ctxRef.current;
    const snapshot = ctx ? snapshotGraphFromEditor(ctx) : graph;
    if (snapshot.nodes.length === 0) return;
    onSave(snapshot);
  }, [graph, onSave]);

  // 重新布局 - 使用自定义布局算法
  const handleRelayout = React.useCallback(() => {
    const ctx = ctxRef.current;
    if (!ctx) return;

    // 获取当前图结构（含业务数据）
    const currentGraph = snapshotGraphFromEditor(ctx);

    // 使用自定义布局算法
    const newGraph = autoLayoutGraph(currentGraph);

    // 转换为 flowgram JSON 格式
    const newJSON = graphToWorkflowJSON(newGraph);

    // 重新加载图
    ctx.document.fromJSON(newJSON);

    // fromJSON 不会带回 data，需把业务数据重新写入 extInfo
    applyExtInfoToNodes(ctx, newGraph.nodes);

    // 调整视口使所有节点可见
    setTimeout(() => {
      ctx.tools.fitView(true);
    }, 100);

    // 更新状态
    setGraph(newGraph);
  }, []);

  // Edge 处理函数
  const handleEdgeUpdate = React.useCallback(
    (index: number, condition: string) => {
      setGraph((prev) => {
        const newEdges = [...prev.edges];
        const edge = newEdges[index];
        if (edge) {
          newEdges[index] = { ...edge, condition: condition || null };
        }
        return { ...prev, edges: newEdges };
      });
    },
    []
  );

  const handleEdgeDelete = React.useCallback(
    (index: number) => {
      setGraph((prev) => {
        const newEdges = prev.edges.filter((_, i) => i !== index);
        return { ...prev, edges: newEdges };
      });
    },
    []
  );

  const handleLoopControlUpdate = React.useCallback(
    (index: number, loopControl: LoopControl | null) => {
      setGraph((prev) => {
        const newEdges = [...prev.edges];
        const edge = newEdges[index];
        if (edge) {
          newEdges[index] = { ...edge, loopControl: loopControl ?? undefined };
        }
        return { ...prev, edges: newEdges };
      });
    },
    []
  );

  const plugins = React.useMemo(() => createEditorPlugins(), []);


  return (
    <div className="flex h-full min-h-0 flex-col">
      <Toolbar
        graph={graph}
        newNodeLabel={newNodeLabel}
        setNewNodeLabel={setNewNodeLabel}
        showEdgePanel={showEdgePanel}
        setShowEdgePanel={setShowEdgePanel}
        showVariablePanel={showVariablePanel}
        setShowVariablePanel={setShowVariablePanel}
        onAddNode={addNode}
        onRelayout={handleRelayout}
        onRemoveSelected={removeSelected}
        selectedId={selectedId}
        tools={tools}
      />
      <div className="flex min-h-0 flex-1 overflow-hidden rounded-b-xl">
        {/* 边配置侧边栏 */}
        {showEdgePanel && (
          <EdgeSidebar
            edges={graph.edges}
            nodes={graph.nodes}
            onClose={() => setShowEdgePanel(false)}
            onEdgeUpdate={handleEdgeUpdate}
            onEdgeDelete={handleEdgeDelete}
            onLoopControlUpdate={handleLoopControlUpdate}
          />
        )}

        {/* 画布区域 */}
        <EditorCanvas
          initialJSON={initialJSON}
          plugins={plugins}
          onReady={handleReady}
          onContentChange={handleContentChange}
          onLoad={handleLoad}
          onTools={setTools}
          selectedNode={selectedNode}
          onPatchSelected={patchSelectedData}
          onCloseConfig={() => setSelectedId(null)}
          showVariablePanel={showVariablePanel}
          graph={graph}
          onCloseVariablePanel={() => setShowVariablePanel(false)}
          cycleNodes={risk.cycleNodes}
        />
      </div>
      <div className="flex justify-end gap-2 border-t p-3">
        <Button type="button" variant="outline" onClick={onCancel}>
          取消
        </Button>
        <Button type="button" onClick={handleSave} disabled={graph.nodes.length === 0 || saving}>
          保存流程
        </Button>
      </div>
    </div>
  );
}
