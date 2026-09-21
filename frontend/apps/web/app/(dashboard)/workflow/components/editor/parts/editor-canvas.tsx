"use client";

/**
 * 画布区域：FreeLayoutEditor 实例 + 节点配置浮层 + 变量面板浮层。
 * 由 FlowgramEditor 编排，业务状态（selectedId/handlers）经 props 注入。
 */
import * as React from "react";
import {
  FreeLayoutEditor,
  type FreeLayoutPluginContext,
  type PlaygroundTools,
  type WorkflowNodeEntity,
  type WorkflowJSON,
  type Plugin,
} from "@flowgram.ai/free-layout-editor";
import type { WorkflowGraph } from "@workspace/domains-workflow/domain";
import { NodeConfigPanel } from "./node-config-panel";
import { VariablePreviewPanel } from "../variable-preview-panel";
import { DefinitionNodeCard, EditorTools, nodeRegistries, type FlowNodeData } from "./node-card";
import { CycleHighlightContext } from "./cycle-context";

interface EditorCanvasProps {
  initialJSON: WorkflowJSON;
  plugins: (ctx: FreeLayoutPluginContext) => Plugin[];
  onReady: (ctx: FreeLayoutPluginContext | null) => void;
  onContentChange: () => void;
  onLoad: (ctx: FreeLayoutPluginContext) => void;
  onTools: (tools: PlaygroundTools | null) => void;
  selectedNode: WorkflowNodeEntity | null;
  onPatchSelected: (patch: Partial<FlowNodeData> | ((data: FlowNodeData) => FlowNodeData)) => void;
  onCloseConfig: () => void;
  showVariablePanel: boolean;
  graph: WorkflowGraph;
  onCloseVariablePanel: () => void;
  cycleNodes?: Set<string>;
}

export function EditorCanvas({
  initialJSON,
  plugins,
  onReady,
  onContentChange,
  onLoad,
  onTools,
  selectedNode,
  onPatchSelected,
  onCloseConfig,
  showVariablePanel,
  graph,
  onCloseVariablePanel,
  cycleNodes,
}: EditorCanvasProps) {
  const highlight = React.useMemo(() => cycleNodes ?? new Set<string>(), [cycleNodes]);
  return (
    <div className="flowgram-editor-root relative min-h-0 flex-1 overflow-hidden">
      <CycleHighlightContext.Provider value={highlight}>
      <FreeLayoutEditor
        ref={onReady}
        initialData={initialJSON}
        nodeRegistries={nodeRegistries}
        materials={{ renderDefaultNode: (props) => <DefinitionNodeCard node={props.node} /> }}
        plugins={plugins}
        onContentChange={onContentChange}
        onLoad={onLoad}
        history={{ enable: true }}
        twoWayConnection
        nodeEngine={{ enable: true }}
        // 新模型：支持原生环，不再拦截成环连线
        // 环的合法性由后端静态分析（SCC + loop_control）校验
        canAddLine={(ctx, fromPort, toPort) => {
          if (fromPort.node === toPort.node) return false; // 禁止自环
          return true;
        }}
      >
        <EditorTools onTools={onTools} />
      </FreeLayoutEditor>
      {selectedNode && (
        <NodeConfigPanel
          node={selectedNode}
          onPatch={onPatchSelected}
          onClose={onCloseConfig}
        />
      )}
      {showVariablePanel && (
        <VariablePreviewPanel graph={graph} onClose={onCloseVariablePanel} />
      )}
      </CycleHighlightContext.Provider>
    </div>
  );
}
