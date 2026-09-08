"use client";

import * as React from "react";
import { Bot, Clock, Play, UserCheck, Webhook, X, ZoomIn, ZoomOut } from "lucide-react";
import {
  FreeLayoutEditor,
  WorkflowNodeRenderer,
  useNodeRender,
  usePlaygroundTools,
  type FreeLayoutPluginContext,
  type PlaygroundTools,
  type WorkflowJSON,
  type WorkflowNodeEntity,
  type WorkflowNodeRegistry,
} from "@flowgram.ai/free-layout-editor";
import { createFreeSnapPlugin } from "@flowgram.ai/free-snap-plugin";
import { createMinimapPlugin } from "@flowgram.ai/minimap-plugin";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Textarea } from "@workspace/ui/components/textarea";
import type {
  WorkflowGraph,
  WorkflowNodeConfig,
  WorkflowNodeSpec,
  WorkflowNodeType,
} from "@workspace/domains-workflow/domain";
import "@flowgram.ai/free-layout-editor/index.css";
import "./flowgram-editor.css";

type FlowNodeData = { name: string; type: WorkflowNodeType; config: WorkflowNodeConfig };

const NODE_TYPE_META: Record<
  WorkflowNodeType,
  { label: string; icon: React.ComponentType<{ className?: string }>; color: string }
> = {
  AGENT: { label: "智能体节点", icon: Bot, color: "text-violet-500" },
  MANUAL: { label: "人工节点", icon: UserCheck, color: "text-amber-500" },
  DELAY: { label: "等待节点", icon: Clock, color: "text-sky-500" },
  HTTP: { label: "HTTP节点", icon: Webhook, color: "text-emerald-500" },
};

const NODE_TYPES = Object.keys(NODE_TYPE_META) as WorkflowNodeType[];

function emptyConfig(type: WorkflowNodeType): WorkflowNodeConfig {
  switch (type) {
    case "AGENT":
      return { prompt: "" };
    case "MANUAL":
      return { title: "", assignees: [] };
    case "DELAY":
      return { seconds: 1 };
    case "HTTP":
      return { method: "GET", url: "", headers: {}, body: "", timeout: 60 };
  }
}

function selectNextLabel(type: WorkflowNodeType, index: number) {
  const labels: Record<WorkflowNodeType, string> = {
    AGENT: "调用智能体",
    MANUAL: "人工确认",
    DELAY: "固定等待",
    HTTP: "调用接口",
  };
  return `${labels[type]} ${index}`;
}

function resolveNodeType(raw: unknown): WorkflowNodeType {
  const s = String(raw ?? "").toUpperCase();
  return NODE_TYPE_META[s as WorkflowNodeType] ? (s as WorkflowNodeType) : "AGENT";
}

function graphToWorkflowJSON(graph: WorkflowGraph): WorkflowJSON {
  return {
    nodes: graph.nodes.map((spec) => ({
      id: spec.key,
      type: spec.type.toLowerCase(),
      meta: { position: { x: spec.x ?? 0, y: spec.y ?? 0 } },
      data: { name: spec.name, type: spec.type, config: { ...spec.config } },
    })),
    edges: graph.edges
      .filter((e) => e.from && e.to)
      .map((e) => ({ sourceNodeID: e.from, targetNodeID: e.to })),
  };
}

function workflowJSONToGraph(json: WorkflowJSON): WorkflowGraph {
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
        x: Math.round(n.meta?.position?.x ?? 0),
        y: Math.round(n.meta?.position?.y ?? 0),
      };
    });
  const edges = (json.edges ?? [])
    .filter((e) => nodeIds.has(e.sourceNodeID) && nodeIds.has(e.targetNodeID))
    .map((e) => ({ from: e.sourceNodeID, to: e.targetNodeID }))
    .filter(
      (e, i, arr) =>
        e.from !== e.to &&
        !arr.slice(0, i).some((prev) => prev.from === e.from && prev.to === e.to),
    );
  return { nodes, edges };
}

const nodeRegistries: WorkflowNodeRegistry[] = NODE_TYPES.map((type) => ({
  type: type.toLowerCase(),
  meta: {
    defaultPorts: [{ type: "input" }, { type: "output" }],
  },
}));

function DefinitionNodeCard({ node }: { node: WorkflowNodeEntity }) {
  const { selected, getExtInfo } = useNodeRender(node);
  const data = (getExtInfo() ?? {}) as Partial<FlowNodeData>;
  const type = data.type ? resolveNodeType(data.type) : "AGENT";
  const meta = NODE_TYPE_META[type];
  const Icon = meta.icon;
  return (
    <WorkflowNodeRenderer
      node={node}
      className={cn(
        "rounded-[0.625rem] border bg-background px-3 py-2 shadow-sm",
        selected ? "outline outline-2 outline-offset-2 outline-primary" : "",
      )}
      style={{ minWidth: "10.5rem" }}
    >
      <div className="flex flex-col gap-1">
        <div className="flex items-center gap-1.5 text-xs font-medium">
          <Icon className={cn("size-3.5", meta.color)} />
          <span className="truncate">{meta.label}</span>
        </div>
        <div className="truncate text-sm font-medium">{data.name || node.id}</div>
        <div className="truncate text-xs text-muted-foreground">{node.id}</div>
      </div>
    </WorkflowNodeRenderer>
  );
}

function EditorTools({ onTools }: { onTools: (tools: PlaygroundTools) => void }) {
  const tools = usePlaygroundTools();
  React.useEffect(() => {
    onTools(tools);
    const timer = window.setTimeout(() => tools.fitView(), 0);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return null;
}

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
    if (ctx) setGraph(workflowJSONToGraph(ctx.document.toJSON()));
  }, []);

  const handleReady = React.useCallback((ctx: FreeLayoutPluginContext | null) => {
    if (!ctx) return;
    if (ctxRef.current !== ctx) ctxRef.current = ctx;
  }, []);

  // initialData 在插件 onReady（图层渲染后）才 fromJSON，晚于 ref 挂载；
  // onLoad 在 document.load() 完成后触发，此时 toJSON 才包含初始图。
  const handleLoad = React.useCallback((ctx: FreeLayoutPluginContext) => {
    setGraph(workflowJSONToGraph(ctx.document.toJSON()));
  }, []);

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
      const col = (i - 1) % 4;
      const row = Math.floor((i - 1) / 4);
      const node = document.createWorkflowNodeByType(
        type.toLowerCase(),
        { x: 40 + col * 240, y: 40 + row * 160 },
        { id: key, data: { name: label, type, config: emptyConfig(type) } },
      );
      document.selectServices.selectNode(node);
      setSelectedId(node.id);
      setNewNodeLabel("");
    },
    [newNodeLabel],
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

  const handleSave = React.useCallback(() => {
    const ctx = ctxRef.current;
    const snapshot = ctx ? workflowJSONToGraph(ctx.document.toJSON()) : graph;
    if (snapshot.nodes.length === 0) return;
    onSave(snapshot);
  }, [graph, onSave]);

  const plugins = React.useMemo(
    () => () => [
      createFreeSnapPlugin({ gridSize: 20, enableGridSnapping: true }),
      createMinimapPlugin({
        // canvas 2D 无法使用 CSS 变量，用半透明中性色同时适配明暗主题。
        // containerStyles 覆盖外层容器的默认 fixed right:30/bottom:70，抬高避开底部按钮行
        canvasStyle: {
          canvasBackground: "rgba(0,0,0,0.2)",
          canvasBorderRadius: 8,
          viewportBackground: "rgba(128,128,128,0.25)",
          viewportBorderColor: "rgba(128,128,128,0.9)",
          nodeColor: "rgba(99,102,241,0.85)",
          overlayColor: "rgba(0,0,0,0.35)",
        },
        containerStyles: { bottom: "6.5rem" },
        // panel 是 DOM，可用 CSS 变量跟随明暗主题（canvas 内部则只能用具体色值）
        panelStyles: {
          backgroundColor: "var(--card, #18181b)",
          border: "1px solid var(--border, rgba(128,128,128,0.35))",
          boxShadow: "none",
        },
      }),
    ],
    [],
  );

  return (
    <div className="flex h-full min-h-0 flex-col">
      <div className="flex flex-wrap items-center gap-2 border-b p-3">
        <span className="mr-1 text-sm text-muted-foreground">添加节点：</span>
        {NODE_TYPES.map((type) => {
          const meta = NODE_TYPE_META[type];
          const Icon = meta.icon;
          return (
            <Button key={type} type="button" size="sm" variant="outline" onClick={() => addNode(type)}>
              <Icon className="size-4" />
              {meta.label}
            </Button>
          );
        })}
        <Input
          type="text"
          value={newNodeLabel}
          placeholder="新节点名称（可选）"
          onChange={(e) => setNewNodeLabel(e.target.value)}
          className="ml-2 max-w-xs"
        />
        <div className="ml-auto flex items-center gap-2">
          <ToolbarZoom tools={tools} />
          <span className="text-xs text-muted-foreground">
            节点 {graph.nodes.length} · 连线 {graph.edges.length}
          </span>
          {selectedId && (
            <Button type="button" size="sm" variant="ghost" onClick={removeSelected}>
              <X className="size-4" />
              删除节点
            </Button>
          )}
        </div>
      </div>
      <div className="flowgram-editor-root relative min-h-0 flex-1 overflow-hidden rounded-b-xl">
        <FreeLayoutEditor
          ref={handleReady}
          initialData={initialJSON}
          nodeRegistries={nodeRegistries}
          materials={{ renderDefaultNode: (props) => <DefinitionNodeCard node={props.node} /> }}
          plugins={plugins}
          onContentChange={handleContentChange}
          onLoad={handleLoad}
          history={{ enable: true }}
          twoWayConnection
        >
          <EditorTools onTools={setTools} />
        </FreeLayoutEditor>
        {selectedNode && (
          <NodeConfigPanel
            node={selectedNode}
            onPatch={patchSelectedData}
            onClose={() => setSelectedId(null)}
          />
        )}
      </div>
      <div className="flex justify-end gap-2 border-t p-3">
        <Button type="button" variant="outline" onClick={onCancel}>
          取消
        </Button>
        <Button type="button" onClick={handleSave} disabled={graph.nodes.length === 0 || saving}>
          <Play className="size-4" />
          保存流程
        </Button>
      </div>
    </div>
  );
}

function ToolbarZoom({ tools }: { tools: PlaygroundTools | null }) {
  if (!tools) return null;
  return (
    <div className="mr-1 flex items-center gap-1">
      <Button
        type="button"
        size="icon"
        variant="ghost"
        className="size-7"
        title="放大"
        onClick={() => tools.zoomin()}
      >
        <ZoomIn className="size-4" />
      </Button>
      <Button
        type="button"
        size="icon"
        variant="ghost"
        className="size-7"
        title="缩小"
        onClick={() => tools.zoomout()}
      >
        <ZoomOut className="size-4" />
      </Button>
    </div>
  );
}

function NodeConfigPanel({
  node,
  onPatch,
  onClose,
}: {
  node: WorkflowNodeEntity;
  onPatch: (patch: Partial<FlowNodeData> | ((data: FlowNodeData) => FlowNodeData)) => void;
  onClose: () => void;
}) {
  const data = (node.getExtInfo() ?? {}) as FlowNodeData;
  const type = data.type ? resolveNodeType(data.type) : "AGENT";
  return (
    <div className="absolute bottom-3 right-3 z-10 w-80 rounded-xl border bg-background p-3 shadow-lg">
      <div className="mb-2 flex items-center justify-between">
        <span className="text-sm font-medium">节点配置</span>
        <Button type="button" size="icon" variant="ghost" className="size-6" onClick={onClose}>
          <X className="size-4" />
        </Button>
      </div>
      <div className="flex flex-col gap-2">
        <Input
          value={data.name ?? ""}
          placeholder="节点名称"
          onChange={(e) => onPatch({ name: e.target.value })}
        />
        <NodeConfigFields
          type={type}
          config={data.config}
          onChange={(patch) => onPatch((d) => ({ ...d, config: { ...d.config, ...patch } }))}
        />
      </div>
    </div>
  );
}

function NodeConfigFields({
  type,
  config,
  onChange,
}: {
  type: WorkflowNodeType;
  config: WorkflowNodeConfig;
  onChange: (patch: Record<string, unknown>) => void;
}) {
  switch (type) {
    case "AGENT":
      return (
        <Textarea
          value={config.prompt ?? ""}
          placeholder="给智能体的指令，如：为负责人创建一条日程"
          rows={4}
          onChange={(e) => onChange({ prompt: e.target.value })}
        />
      );
    case "MANUAL":
      return (
        <div className="flex flex-col gap-2">
          <Input
            value={config.title ?? ""}
            placeholder="审批标题，如：同意发布吗？"
            onChange={(e) => onChange({ title: e.target.value })}
          />
          <Input
            value={(config.assignees as string[] | undefined)?.join(",") ?? ""}
            placeholder="审批人（逗号分隔），如：admin"
            onChange={(e) =>
              onChange({
                assignees: e.target.value
                  .split(/[,，]/)
                  .map((s) => s.trim())
                  .filter(Boolean),
              })
            }
          />
        </div>
      );
    case "DELAY":
      return (
        <Input
          type="number"
          min={0}
          value={config.seconds ?? 0}
          placeholder="等待秒数"
          onChange={(e) => onChange({ seconds: Number(e.target.value) || 0 })}
        />
      );
    case "HTTP":
      return (
        <div className="flex flex-col gap-2">
          <div className="flex gap-2">
            <Select
              value={config.method ?? "GET"}
              onValueChange={(v: string) => onChange({ method: v })}
            >
              <SelectTrigger className="w-28">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {["GET", "POST", "PUT", "DELETE", "PATCH"].map((m) => (
                  <SelectItem key={m} value={m}>
                    {m}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <Input
              value={config.url ?? ""}
              placeholder="https://example.com/api"
              onChange={(e) => onChange({ url: e.target.value })}
            />
          </div>
          <Input
            type="number"
            min={1}
            value={config.timeout ?? 60}
            placeholder="超时秒数"
            onChange={(e) => onChange({ timeout: Number(e.target.value) || 60 })}
          />
          <Textarea
            value={typeof config.body === "string" ? (config.body as string) : JSON.stringify(config.body ?? {})}
            placeholder="请求体（JSON，可选）"
            rows={3}
            onChange={(e) => onChange({ body: e.target.value })}
          />
        </div>
      );
  }
}