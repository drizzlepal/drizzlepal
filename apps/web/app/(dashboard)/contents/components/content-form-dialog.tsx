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
import { MarkdownEditor } from "@workspace/ui/components/markdown-editor";
import { RichTextEditor } from "@workspace/ui/components/rich-text-editor";
import { SourceEditor } from "@workspace/ui/components/source-editor";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import { TreeSelectMultiple } from "@workspace/ui/components/tree-select-multiple";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { CONTENT_BODY_FORMATS, CONTENT_STATUSES, CONTENT_STATUS_LABELS, CONTENT_TYPES, CONTENT_TYPE_LABELS, CONTENT_VISIBILITIES, CONTENT_VISIBILITY_LABELS } from "@workspace/domains-content/domain";
import type { Content } from "@workspace/domains-content/domain";
import type { ContentFormState } from "@workspace/domains-content/application";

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
              {form.bodyFormat === "MARKDOWN" ? (
                <span className="text-xs text-muted-foreground">
                  支持 Markdown 语法与实时预览
                </span>
              ) : form.bodyFormat === "HTML" ? (
                <span className="text-xs text-muted-foreground">
                  富文本可视化编辑，支持源码与预览
                </span>
              ) : (
                <span className="text-xs text-muted-foreground">
                  纯文本内容，支持预览
                </span>
              )}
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
            {form.bodyFormat === "MARKDOWN" ? (
              <MarkdownEditor
                value={form.body}
                onChange={(body) => update("body", body)}
                className="h-80"
                placeholder={"# 标题\n\n正文内容…"}
              />
            ) : form.bodyFormat === "HTML" ? (
              <RichTextEditor
                value={form.body}
                onChange={(body) => update("body", body)}
                className="h-80"
                placeholder="输入或粘贴 HTML 内容…"
              />
            ) : (
              <SourceEditor
                value={form.body}
                onChange={(body) => update("body", body)}
                className="h-80"
                placeholder="输入正文内容…"
              />
            )}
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
