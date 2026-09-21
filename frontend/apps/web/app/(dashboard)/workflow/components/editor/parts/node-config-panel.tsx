"use client";

import * as React from "react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { X } from "lucide-react";
import type { WorkflowNodeEntity } from "@flowgram.ai/free-layout-editor";
import { InputMappingPanel, OutputMappingPanel } from "../mapping-panel";
import { emptyConfig, resolveNodeType } from "./node-config-shared";
import { NodeConfigFields } from "./node-config-fields";
import type { FlowNodeData } from "./node-card";

interface NodeConfigPanelProps {
  node: WorkflowNodeEntity;
  onPatch: (patch: Partial<FlowNodeData> | ((data: FlowNodeData) => FlowNodeData)) => void;
  onClose: () => void;
}

export function NodeConfigPanel({ node, onPatch, onClose }: NodeConfigPanelProps) {
  const data = (node.getExtInfo() ?? {}) as FlowNodeData;
  const type = resolveNodeType(data.type);
  const [activeTab, setActiveTab] = React.useState<"config" | "mapping">("config");

  return (
    <div className="absolute bottom-3 right-3 z-10 w-96 rounded-xl border bg-background p-3 shadow-lg">
      <div className="mb-2 flex items-center justify-between">
        <div className="flex items-center gap-2">
          <span className="text-sm font-medium">节点配置</span>
          <div className="flex rounded-md border">
            <button
              type="button"
              className={`px-2 py-1 text-xs ${activeTab === "config" ? "bg-muted" : ""}`}
              onClick={() => setActiveTab("config")}
            >
              配置
            </button>
            <button
              type="button"
              className={`px-2 py-1 text-xs ${activeTab === "mapping" ? "bg-muted" : ""}`}
              onClick={() => setActiveTab("mapping")}
            >
              映射
            </button>
          </div>
        </div>
        <Button type="button" size="icon" variant="ghost" className="size-6" onClick={onClose}>
          <X className="size-4" />
        </Button>
      </div>

      {activeTab === "config" ? (
        <div className="flex flex-col gap-2">
          <Input
            value={data.name ?? ""}
            placeholder="节点名称"
            onChange={(e) => onPatch({ name: e.target.value })}
          />
          <NodeConfigFields
            type={type}
            config={data.config ?? emptyConfig(type)}
            onChange={(patch) =>
              onPatch((d) => ({
                ...d,
                config: { ...(d.config ?? emptyConfig(type)), ...patch },
              }))
            }
          />
        </div>
      ) : (
        <div className="max-h-64 space-y-4 overflow-auto">
          <div>
            <label className="mb-1 block text-xs font-medium text-muted-foreground">
              输入映射
            </label>
            <InputMappingPanel
              mapping={data.inputMapping}
              onChange={(mapping) => onPatch({ inputMapping: mapping })}
            />
          </div>
          <hr className="border-border" />
          <div>
            <label className="mb-1 block text-xs font-medium text-muted-foreground">
              输出映射
            </label>
            <OutputMappingPanel
              mapping={data.outputMapping}
              onChange={(mapping) => onPatch({ outputMapping: mapping })}
            />
          </div>
        </div>
      )}
    </div>
  );
}

