"use client";

// 工具管理对话框：内置工具列表（只能改信息/状态/标签，内置不可删码）+ 表单。
// 表单含图标上传（内容附件）、启用开关、标签多选与保存/重置。

import * as React from "react";

import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Label } from "@workspace/ui/components/label";
import { Textarea } from "@workspace/ui/components/textarea";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import { Upload } from "lucide-react";
import {
  TOOL_CATEGORIES,
  TOOL_CATEGORY_LABELS,
  type Tool,
  type ToolTag,
  type ToolCategory,
} from "@workspace/domains-tool/domain";
import {
  toToolCreatePayload,
  toToolUpdatePayload,
  type ToolFormState,
} from "@workspace/domains-tool/application";
import {
  createTool,
  fetchAdminToolById,
  fetchAdminToolPage,
  updateTool,
  uploadToolIconAction,
} from "@/lib/client/apis/tool-api";
import { Permission, useHasResource } from "@/components/permission";

/** 新建工具动作级资源码（后端 ToolAdminAppServiceImpl.RESOURCE_CREATE）。 */
const RESOURCE_TOOL_CREATE = "api.admin.tools.create";

/** 编辑工具动作级资源码（后端 ToolAdminAppServiceImpl.RESOURCE_UPDATE）。 */
const RESOURCE_TOOL_UPDATE = "api.admin.tools.update";

interface ToolAdminDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editingId: string | null;
  form: ToolFormState;
  onFormChange: (form: ToolFormState) => void;
  tagOptions: ToolTag[];
  onEditTool: (tool: Tool) => void;
  onCreateNew: () => void;
  onSaved: () => void;
}

export function ToolAdminDialog({
  open,
  onOpenChange,
  editingId,
  form,
  onFormChange,
  tagOptions,
  onEditTool,
  onCreateNew,
  onSaved,
}: ToolAdminDialogProps) {
  const [tools, setTools] = React.useState<Tool[]>([]);
  const [listLoading, setListLoading] = React.useState(false);
  const [saving, setSaving] = React.useState(false);
  const [listKeyword, setListKeyword] = React.useState("");
  const [uploadingIcon, setUploadingIcon] = React.useState(false);

  // 图标上传是保存流程的一部分：新建时受 create 约束，编辑时受 update 约束，故取或关系。
  const canCreateTool = useHasResource(RESOURCE_TOOL_CREATE);
  const canUpdateTool = useHasResource(RESOURCE_TOOL_UPDATE);
  const canUploadIcon = canCreateTool || canUpdateTool;

  React.useEffect(() => {
    if (!open) return;
    setListLoading(true);
    fetchAdminToolPage({ page: 1, size: 100, keyword: listKeyword || undefined })
      .then((result) => setTools(result.records))
      .catch((error) => toast.error(getErrorMessage(error, "加载工具列表失败")))
      .finally(() => setListLoading(false));
  }, [open, listKeyword]);

  const handleSelectTool = React.useCallback(
    async (tool: Tool) => {
      try {
        const detail = await fetchAdminToolById(tool.id);
        onEditTool(detail);
      } catch {
        onEditTool(tool);
      }
    },
    [onEditTool],
  );

  const handleSave = async () => {
    if (!form.name.trim()) {
      toast.error("请填写工具名称");
      return;
    }
    if (!editingId && !form.code.trim()) {
      toast.error("请填写工具编码");
      return;
    }

    // 前端二次防护：按钮已按资源码隐藏，这里再拦一次，避免被程序化触发。
    if (!(editingId ? canUpdateTool : canCreateTool)) {
      toast.error("没有工具管理权限");
      return;
    }

    setSaving(true);
    try {
      if (editingId) {
        await updateTool(editingId, toToolUpdatePayload(form));
        toast.success("工具已更新");
      } else {
        await createTool(toToolCreatePayload(form));
        toast.success("工具已创建");
      }
      const result = await fetchAdminToolPage({ page: 1, size: 100, keyword: listKeyword || undefined });
      setTools(result.records);
      onSaved();
    } catch (error) {
      toast.error(getErrorMessage(error, "保存失败"));
    } finally {
      setSaving(false);
    }
  };

  const handleIconUpload = async (file: File | undefined) => {
    if (!file) return;
    setUploadingIcon(true);
    try {
      const result = await uploadToolIconAction(file);
      onFormChange({ ...form, icon: `att:${result.attachmentId}` });
      toast.success("图标已上传");
    } catch (error) {
      toast.error(getErrorMessage(error, "图标上传失败"));
    } finally {
      setUploadingIcon(false);
    }
  };

  const toggleFormTag = (tagId: string) => {
    onFormChange({
      ...form,
      tagIds: form.tagIds.includes(tagId)
        ? form.tagIds.filter((id) => id !== tagId)
        : [...form.tagIds, tagId],
    });
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-3xl" data-testid="tool-admin-dialog">
        <DialogHeader>
          <DialogTitle>管理工具</DialogTitle>
        </DialogHeader>

        <div className="space-y-4">
          <Input
            placeholder="搜索工具"
            value={listKeyword}
            onChange={(event) => setListKeyword(event.target.value)}
          />

          <div className="max-h-32 overflow-y-auto rounded border">
            <div className="flex flex-wrap gap-2 p-2">
              {listLoading ? (
                <p className="text-muted-foreground text-dp-sm">加载中…</p>
              ) : tools.length === 0 ? (
                <p className="text-muted-foreground text-dp-sm">暂无工具</p>
              ) : (
                tools.map((tool) => (
                  <button
                    key={tool.id}
                    type="button"
                    onClick={() => void handleSelectTool(tool)}
                    className={cn(
                      "inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[0.6875rem] transition-colors",
                      editingId === tool.id
                        ? "border-foreground bg-foreground text-background"
                        : "text-muted-foreground hover:text-foreground",
                    )}
                  >
                    {editingId === tool.id ? (
                      <span className="rounded-full border px-1.5" />
                    ) : null}
                    {tool.name}
                    {tool.builtIn ? (
                      <Badge variant="outline" className="text-[0.625rem]">
                        内置
                      </Badge>
                    ) : null}
                  </button>
                ))
              )}
            </div>
          </div>

          <div className="grid gap-3 md:grid-cols-2">
            <div className="space-y-1">
              <Label htmlFor="tool-name">名称</Label>
              <Input
                id="tool-name"
                value={form.name}
                onChange={(event) => onFormChange({ ...form, name: event.target.value })}
              />
            </div>
            <div className="space-y-1">
              <Label htmlFor="tool-code">编码{editingId ? "（不可改）" : ""}</Label>
              <Input
                id="tool-code"
                value={form.code}
                disabled={Boolean(editingId)}
                onChange={(event) => onFormChange({ ...form, code: event.target.value })}
              />
            </div>
          </div>

          <div className="space-y-1">
            <Label htmlFor="tool-description">描述</Label>
            <Textarea
              id="tool-description"
              rows={2}
              value={form.description}
              onChange={(event) => onFormChange({ ...form, description: event.target.value })}
            />
          </div>

          <div className="grid gap-3 md:grid-cols-3">
            <div className="space-y-1">
              <Label>类别</Label>
              <select
                className="h-9 w-full rounded-md border bg-transparent px-2 text-dp-md"
                value={form.category}
                onChange={(event) =>
                  onFormChange({ ...form, category: event.target.value as ToolCategory })
                }
              >
                {TOOL_CATEGORIES.map((item) => (
                  <option key={item} value={item}>
                    {TOOL_CATEGORY_LABELS[item]}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <Label htmlFor="tool-sort">排序</Label>
              <Input
                id="tool-sort"
                type="number"
                value={String(form.sortOrder)}
                onChange={(event) =>
                  onFormChange({ ...form, sortOrder: Number(event.target.value) || 0 })
                }
              />
            </div>
            <div className="flex items-center gap-2 rounded-md border px-3 py-2">
              <Checkbox
                id="tool-enabled"
                checked={form.enabled}
                onCheckedChange={(checked) =>
                  onFormChange({ ...form, enabled: checked === true })
                }
              />
              <Label htmlFor="tool-enabled" className="cursor-pointer">
                启用
              </Label>
            </div>
          </div>

          <div className="space-y-2">
            <Label>图标</Label>
            <div className="flex items-center gap-3">
              {canUploadIcon ? (
                <label className="inline-flex h-9 cursor-pointer items-center gap-1.5 rounded-md border px-3 text-dp-md">
                  <Upload className="h-4 w-4" />
                  {uploadingIcon ? "上传中…" : "选择图片"}
                  <input
                    className="hidden"
                    type="file"
                    accept="image/png,image/jpeg,image/webp,image/svg+xml,image/x-icon,image/vnd.microsoft.icon"
                    onChange={(event) => void handleIconUpload(event.target.files?.[0])}
                  />
                </label>
              ) : null}
              <span className="truncate text-muted-foreground text-dp-sm">
                {form.icon || "未设置（使用默认图标）"}
              </span>
            </div>
          </div>

          <div className="space-y-2">
            <Label>标签</Label>
            <div className="flex flex-wrap gap-2">
              {tagOptions.map((tag) => {
                const active = form.tagIds.includes(tag.id);
                return (
                  <button
                    key={tag.id}
                    type="button"
                    onClick={() => toggleFormTag(tag.id)}
                    className={cn(
                      "rounded-full border px-2.5 py-1 text-[0.6875rem] transition-colors",
                      active ? "border-foreground bg-foreground text-background" : "text-muted-foreground",
                    )}
                    style={tag.color ? (active ? { backgroundColor: tag.color } : { borderColor: tag.color, color: tag.color }) : undefined}
                  >
                    {tag.name}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="flex items-center justify-end gap-2">
            <Permission resource={RESOURCE_TOOL_CREATE}>
              <Button variant="outline" onClick={onCreateNew} disabled={saving}>
                新建
              </Button>
            </Permission>
            {/* 保存按钮按当前模式对应资源码：编辑已有工具需 update，新建需 create */}
            <Permission resource={editingId ? RESOURCE_TOOL_UPDATE : RESOURCE_TOOL_CREATE}>
              <Button onClick={() => void handleSave()} disabled={saving}>
                {saving ? "保存中…" : "保存"}
              </Button>
            </Permission>
          </div>
        </div>
      </DialogContent>
    </Dialog>
  );
}
