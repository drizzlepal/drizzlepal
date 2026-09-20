"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { Textarea } from "@workspace/ui/components/textarea";
import {
  createWorkflowDefinition,
  updateWorkflowDefinition,
} from "@/lib/workflow-api";
import type { WorkflowDefinition, WorkflowGraph } from "@workspace/domains-workflow/domain";
import { FlowgramEditor } from "./flowgram-editor";

interface Props {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: WorkflowDefinition | null;
  onSaved: () => void;
}

export function WorkflowDefinitionDialog({ open, onOpenChange, editing, onSaved }: Props) {
  const [code, setCode] = React.useState("");
  const [name, setName] = React.useState("");
  const [description, setDescription] = React.useState("");
  const [saving, setSaving] = React.useState(false);

  React.useEffect(() => {
    if (open) {
      setCode(editing?.code ?? "");
      setName(editing?.name ?? "");
      setDescription(editing?.description ?? "");
    }
  }, [open, editing]);

  const handleSaveGraph = React.useCallback(
    async (graph: WorkflowGraph) => {
      if (!code.trim()) {
        toast.error("请填写流程编码");
        return;
      }
      if (!name.trim()) {
        toast.error("请填写流程名称");
        return;
      }
      setSaving(true);
      try {
        const payload = {
          code: code.trim(),
          name: name.trim(),
          description: description.trim() || null,
          graph,
        };
        if (editing) await updateWorkflowDefinition(editing.id, payload);
        else await createWorkflowDefinition(payload);
        toast.success(editing ? "流程定义已更新" : "流程定义已创建");
        onOpenChange(false);
        onSaved();
      } catch (error) {
        toast.error("保存失败", { description: getErrorMessage(error, "请稍后重试") });
      } finally {
        setSaving(false);
      }
    },
    [code, name, description, editing, onOpenChange, onSaved],
  );

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="!w-[90vw] !h-[90vh] !max-w-[90vw] !max-h-[90vh] !translate-x-[-50%] !translate-y-[-50%] !top-[50%] !left-[50%] !p-0 !gap-0 !flex !flex-col">
        <DialogHeader className="!px-4 !pt-4 !pb-2 shrink-0">
          <DialogTitle>{editing ? "编辑流程定义" : "新建流程定义"}</DialogTitle>
          <DialogDescription>
            配置流程节点与连线，保存为草稿后可发布并手动触发。
          </DialogDescription>
        </DialogHeader>
        <div className="grid flex-1 min-h-0 min-w-0 grid-cols-[16rem_1fr] gap-2 px-4 pb-4">
          <div className="flex flex-col gap-3 p-1">
            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium">流程编码</label>
              <Input
                value={code}
                placeholder="如 announce-publish"
                disabled={Boolean(editing)}
                onChange={(e) => setCode(e.target.value)}
              />
            </div>
            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium">流程名称</label>
              <Input
                value={name}
                placeholder="如 内容发布审批"
                onChange={(e) => setName(e.target.value)}
              />
            </div>
            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium">描述</label>
              <Textarea
                value={description}
                rows={4}
                placeholder="可选"
                onChange={(e) => setDescription(e.target.value)}
              />
            </div>
          </div>
          <div className="min-h-0 min-w-0 overflow-hidden rounded-xl border h-full">
            <FlowgramEditor
              initialGraph={
                editing?.graph ?? { nodes: [], edges: [] }
              }
              onSave={handleSaveGraph}
              onCancel={() => onOpenChange(false)}
              saving={saving}
            />
          </div>
        </div>
      </DialogContent>
    </Dialog>
  );
}