"use client";

import * as React from "react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Button } from "@workspace/ui/components/button";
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
import { TreeSelectMultiple } from "@workspace/ui/components/tree-select-multiple";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import {
  CONTENT_BODY_FORMATS,
  CONTENT_BODY_FORMAT_LABELS,
  CONTENT_STATUSES,
  CONTENT_STATUS_LABELS,
  CONTENT_TYPES,
  CONTENT_TYPE_LABELS,
  CONTENT_VISIBILITIES,
  CONTENT_VISIBILITY_LABELS,
} from "@workspace/domains-content/domain";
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

type Step = "type" | "info" | "body";

const STEPS: { id: Step; label: string }[] = [
  { id: "type", label: "类型与标题" },
  { id: "info", label: "基本信息" },
  { id: "body", label: "编辑正文" },
];

const STEP_DESCRIPTIONS: Record<Step, string> = {
  type: "选择内容类型，并填写标题与描述（必填）",
  info: "填写内容的基本信息：状态、可见性、标签等",
  body: "选择正文格式，并按所选格式编写正文内容",
};

const RequiredMark = () => (
  <span aria-hidden className="ml-0.5 text-destructive">
    *
  </span>
);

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
  const [step, setStep] = React.useState<Step>("type");

  React.useEffect(() => {
    if (open) setStep("type");
  }, [open]);

  const update = <K extends keyof ContentFormState>(
    key: K,
    value: ContentFormState[K],
  ) => onFormChange({ ...form, [key]: value });

  const selectedTagIds = form.tagIds.map((id) => `tag:${id}`);

  const canLeaveTypeStep = Boolean(
    form.title.trim() && form.summary.trim(),
  );

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent
        className="flex h-[82vh] w-[82vw] flex-col sm:max-w-none"
        closeOnOverlayClick={false}
      >
        <DialogHeader>
          <DialogTitle>{editing ? "编辑内容" : "新建内容"}</DialogTitle>
          <DialogDescription>{STEP_DESCRIPTIONS[step]}</DialogDescription>
        </DialogHeader>

        <div className="flex shrink-0 items-center gap-4">
          {STEPS.map((item, index) => {
            const active = step === item.id;
            const done = index < STEPS.findIndex((s) => s.id === step);
            return (
              <React.Fragment key={item.id}>
                <div
                  className={`flex items-center gap-1.5 ${active ? "text-primary" : "text-muted-foreground"}`}
                >
                  <span
                    className={`flex size-5 items-center justify-center rounded-full text-xs font-medium ${
                      active
                        ? "bg-primary text-primary-foreground"
                        : done
                          ? "bg-primary/80 text-primary-foreground"
                          : "bg-muted text-muted-foreground"
                    }`}
                  >
                    {done ? "✓" : index + 1}
                  </span>
                  <span className="text-xs font-medium">{item.label}</span>
                </div>
                {index < STEPS.length - 1 ? (
                  <div className="h-px flex-1 bg-border" />
                ) : null}
              </React.Fragment>
            );
          })}
        </div>

        <div className="min-h-0 flex-1 overflow-y-auto pr-1">
          {step === "type" ? (
            <div className="grid gap-4">
              <div className="space-y-2">
                <label className="text-sm font-medium">内容类型</label>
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
                <label className="text-sm font-medium" htmlFor="content-title">
                  标题
                  <RequiredMark />
                </label>
                <Input
                  id="content-title"
                  placeholder="例如：需求评审纪要"
                  value={form.title}
                  onChange={(event) => update("title", event.target.value)}
                />
              </div>
              <div className="space-y-2">
                <label className="text-sm font-medium" htmlFor="content-summary">
                  描述
                  <RequiredMark />
                </label>
                <Textarea
                  id="content-summary"
                  placeholder="一句话概括内容要点"
                  value={form.summary}
                  onChange={(event) => update("summary", event.target.value)}
                />
              </div>
            </div>
          ) : step === "info" ? (
            <div className="grid gap-4">
              <div className="grid gap-4 sm:grid-cols-2">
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
          ) : (
            <div className="flex h-full min-h-0 flex-col gap-4">
              <div className="space-y-2">
                <label className="text-sm font-medium" htmlFor="content-body">
                  正文格式
                </label>
                <div className="flex items-center justify-between">
                  <span className="text-xs text-muted-foreground">
                    {form.bodyFormat === "MARKDOWN"
                      ? "支持 Markdown 语法与实时预览"
                      : form.bodyFormat === "HTML"
                        ? "富文本可视化编辑，支持源码与预览"
                        : "纯文本内容，支持预览"}
                  </span>
                  <Select
                    value={form.bodyFormat}
                    onValueChange={(value) => update("bodyFormat", value)}
                  >
                    <SelectTrigger className="w-40 h-8">
                      <SelectValue placeholder="选择正文格式" />
                    </SelectTrigger>
                    <SelectContent>
                      {CONTENT_BODY_FORMATS.map((format) => (
                        <SelectItem key={format} value={format}>
                          {CONTENT_BODY_FORMAT_LABELS[format] ?? format}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                </div>
              </div>
              <div className="flex min-h-0 flex-1 flex-col space-y-2">
                <label className="text-sm font-medium" htmlFor="content-body-editor">
                  正文
                </label>
                <div className="min-h-0 flex-1">
                  {form.bodyFormat === "MARKDOWN" ? (
                    <MarkdownEditor
                      value={form.body}
                      onChange={(body) => update("body", body)}
                      className="h-full min-h-80"
                      placeholder={"# 标题\n\n正文内容…"}
                    />
                  ) : form.bodyFormat === "HTML" ? (
                    <RichTextEditor
                      value={form.body}
                      onChange={(body) => update("body", body)}
                      className="h-full min-h-80"
                      placeholder="输入或粘贴 HTML 内容…"
                    />
                  ) : (
                    <SourceEditor
                      value={form.body}
                      onChange={(body) => update("body", body)}
                      className="h-full min-h-80"
                      placeholder="输入正文内容…"
                    />
                  )}
                </div>
              </div>
            </div>
          )}
        </div>

        <DialogFooter>
          {step === "type" ? (
            <>
              <Button variant="outline" onClick={() => onOpenChange(false)}>
                取消
              </Button>
              <Button onClick={() => setStep("info")} disabled={!canLeaveTypeStep}>
                下一步
              </Button>
            </>
          ) : step === "info" ? (
            <>
              <Button
                variant="outline"
                onClick={() => setStep("type")}
                disabled={saving}
              >
                上一步
              </Button>
              <Button onClick={() => setStep("body")}>下一步</Button>
            </>
          ) : (
            <>
              <Button
                variant="outline"
                onClick={() => setStep("info")}
                disabled={saving}
              >
                上一步
              </Button>
              <Button onClick={onSave} disabled={saving || !canSubmit}>
                {saving ? "保存中…" : "保存"}
              </Button>
            </>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}