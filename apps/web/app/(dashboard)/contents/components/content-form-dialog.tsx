"use client";

import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { Textarea } from "@workspace/ui/components/textarea";
import { DialogFooterActions } from "@/components/dialog-footer-actions";
import { TreeSelectMultiple } from "@workspace/ui/components/tree-select-multiple";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import {
  CONTENT_BODY_FORMATS,
  CONTENT_STATUSES,
  CONTENT_STATUS_LABELS,
  CONTENT_TYPES,
  CONTENT_TYPE_LABELS,
  CONTENT_VISIBILITIES,
  CONTENT_VISIBILITY_LABELS,
} from "@/lib/models";
import type { Content } from "@/lib/models";
import type { ContentFormState } from "./content-form";

interface ContentFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: Content | null;
  form: ContentFormState;
  onFormChange: (next: ContentFormState) => void;
  saving: boolean;
  canSubmit: boolean;
  onSave: () => void;
  tagTree?: TreeNodeData[];
}

export function ContentFormDialog({
  open,
  onOpenChange,
  editing,
  form,
  onFormChange,
  saving,
  canSubmit,
  onSave,
  tagTree,
}: ContentFormDialogProps) {
  const update = <K extends keyof ContentFormState>(
    key: K,
    value: ContentFormState[K],
  ) => onFormChange({ ...form, [key]: value });

  const selectedTagIds = form.tagIds.map((id) => `tag:${id}`);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑内容" : "新建内容"}</DialogTitle>
          <DialogDescription>
            {editing
              ? `修改内容「${editing.title}」的类型、正文与发布状态`
              : "创建一条新的内容，支持类型、状态与可见性设置"}
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="content-title">
              标题
            </label>
            <Input
              id="content-title"
              placeholder="例如：需求评审纪要"
              value={form.title}
              onChange={(event) => update("title", event.target.value)}
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-3">
            <div className="space-y-2">
              <label className="text-sm font-medium">类型</label>
              <Select
                value={form.type}
                onValueChange={(value) =>
                  update("type", value as ContentFormState["type"])
                }
              >
                <SelectTrigger>
                  <SelectValue placeholder="选择类型" />
                </SelectTrigger>
                <SelectContent>
                  {CONTENT_TYPES.map((type) => (
                    <SelectItem key={type} value={type}>
                      {CONTENT_TYPE_LABELS[type]}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">状态</label>
              <Select
                value={form.status}
                onValueChange={(value) =>
                  update("status", value as ContentFormState["status"])
                }
              >
                <SelectTrigger>
                  <SelectValue placeholder="选择状态" />
                </SelectTrigger>
                <SelectContent>
                  {CONTENT_STATUSES.map((status) => (
                    <SelectItem key={status} value={status}>
                      {CONTENT_STATUS_LABELS[status]}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium">可见性</label>
              <Select
                value={form.visibility}
                onValueChange={(value) =>
                  update("visibility", value as ContentFormState["visibility"])
                }
              >
                <SelectTrigger>
                  <SelectValue placeholder="选择可见性" />
                </SelectTrigger>
                <SelectContent>
                  {CONTENT_VISIBILITIES.map((visibility) => (
                    <SelectItem key={visibility} value={visibility}>
                      {CONTENT_VISIBILITY_LABELS[visibility]}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="content-summary">
              摘要
            </label>
            <Textarea
              id="content-summary"
              placeholder="一句话概括内容要点"
              value={form.summary}
              onChange={(event) => update("summary", event.target.value)}
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium" htmlFor="content-body">
              正文
            </label>
            <div className="flex items-center justify-between">
              <span className="text-xs text-muted-foreground">
                {form.body.length} 字符
              </span>
              <Select
                value={form.bodyFormat}
                onValueChange={(value) => update("bodyFormat", value)}
              >
                <SelectTrigger className="w-36 h-8">
                  <SelectValue placeholder="正文格式" />
                </SelectTrigger>
                <SelectContent>
                  {CONTENT_BODY_FORMATS.map((format) => (
                    <SelectItem key={format} value={format}>
                      {format}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <Textarea
              id="content-body"
              className="min-h-40 font-mono text-sm"
              placeholder={form.bodyFormat === "MARKDOWN" ? "# 标题\n\n正文内容…" : "输入正文内容…"}
              value={form.body}
              onChange={(event) => update("body", event.target.value)}
            />
          </div>
          <div className="space-y-2">
            <label className="text-sm font-medium">标签</label>
            <TreeSelectMultiple
              data={tagTree ?? []}
              value={selectedTagIds}
              onValueChange={(value) =>
                update(
                  "tagIds",
                  value
                    .filter((id) => id.startsWith("tag:"))
                    .map((id) => id.slice("tag:".length)),
                )
              }
              placeholder={tagTree?.length ? "按分类选择标签…" : "暂无可用标签"}
              disabled={!tagTree?.length}
            />
          </div>
          {editing ? (
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="content-change-note">
                变更说明
              </label>
              <Input
                id="content-change-note"
                placeholder="本次修改的变更说明（会记入修订历史）"
                value={form.changeNote}
                onChange={(event) => update("changeNote", event.target.value)}
              />
            </div>
          ) : null}
        </div>
        <DialogFooter>
          <DialogFooterActions
            onCancel={() => onOpenChange(false)}
            onSave={onSave}
            saving={saving}
            canSubmit={canSubmit}
          />
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
