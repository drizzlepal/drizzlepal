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
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { ContentTagPicker } from "./content-tag-picker";
import {
  CONTENT_BODY_FORMAT_LABELS,
  CONTENT_TYPES,
  CONTENT_TYPE_BODY_FORMATS,
  CONTENT_TYPE_LABELS,
  CONTENT_VISIBILITIES,
  CONTENT_VISIBILITY_LABELS,
  defaultBodyFormat,
  typeAllowsBody,
} from "@workspace/domains-content/domain";
import type { Content } from "@workspace/domains-content/domain";
import {
  EMPTY_FORM,
  toFormState,
  validateContentBody,
  type ContentFormState,
} from "@workspace/domains-content/application";
import { uploadContentAttachment } from "@/lib/client/apis/content-api";
import { Permission, useHasResource } from "@/components/permission";

/** 新建内容尚未落库时暂存的图片：先用 blob URL 占位预览，保存时随内容一起上传并替换为正式附件地址。 */
export interface PendingImageUpload {
  placeholderUrl: string;
  file: File;
}

interface ContentFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: Content | null;
  onSave: (form: ContentFormState, pendingUploads: PendingImageUpload[]) => void;
  saving: boolean;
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
  info: "填写内容的基本信息：可见性、标签等",
  body: "选择正文格式，并按所选格式编写正文内容",
};

/** 按类型能力收敛步骤：无正文类型（MULTIMEDIA）不出「编辑正文」步。 */
function stepsForBodyType(allowsBody: boolean) {
  return allowsBody ? STEPS : STEPS.filter((step) => step.id !== "body");
}

const RequiredMark = () => (
  <span aria-hidden className="ml-0.5 text-destructive">
    *
  </span>
);

const EMPTY_TAG_TREE: TreeNodeData[] = [];

export function ContentFormDialog({
  open,
  onOpenChange,
  editing,
  onSave,
  saving,
  tagTree,
}: ContentFormDialogProps) {
  const [step, setStep] = React.useState<Step>("type");
  const [form, setForm] = React.useState<ContentFormState>(EMPTY_FORM);
  const [tagTreeData, setTagTreeData] = React.useState<TreeNodeData[]>(
    tagTree ?? EMPTY_TAG_TREE,
  );
  /** 保存按钮门禁：新建走 api.contents.create，编辑走 api.contents.update（后端同码校验）。 */
  const saveResource = editing ? "api.contents.update" : "api.contents.create";
  /** 正文插图走附件上传，需 api.contents.attachment.manage；无权限时不挂载上传入口。 */
  const canManageAttachments = useHasResource("api.contents.attachment.manage");
  /** 把图片上传到当前内容的 MinIO 附件，返回站内相对路径（渲染时由后端 302 到预签名直链，永不过期）。 */
  const pendingUploadsRef = React.useRef<PendingImageUpload[]>([]);

  const handleImageUpload = React.useCallback(
    async (file: File): Promise<string> => {
      const contentId = editing?.id;
      if (!contentId) {
        const placeholderUrl = URL.createObjectURL(file);
        pendingUploadsRef.current.push({ placeholderUrl, file });
        return placeholderUrl;
      }
      const attachment = await uploadContentAttachment(contentId, file);
      return `/api/contents/${contentId}/attachments/${attachment.id}/raw`;
    },
    [editing?.id],
  );

  React.useEffect(() => {
    if (open) {
      setStep("type");
      setForm(editing ? toFormState(editing) : EMPTY_FORM);
    } else {
      for (const item of pendingUploadsRef.current) {
        URL.revokeObjectURL(item.placeholderUrl);
      }
      pendingUploadsRef.current = [];
    }
  }, [open, editing]);

  React.useEffect(() => {
    setTagTreeData(tagTree ?? EMPTY_TAG_TREE);
  }, [tagTree]);

  const update = <K extends keyof ContentFormState>(
    key: K,
    value: ContentFormState[K],
  ) => setForm((prev) => ({ ...prev, [key]: value }));

  const allowsBody = typeAllowsBody(form.type);
  const steps = stepsForBodyType(allowsBody);
  const bodyFormats = CONTENT_TYPE_BODY_FORMATS[form.type];

  const canLeaveTypeStep = Boolean(
    form.title.trim() && form.summary.trim(),
  );
  const canSubmit = Boolean(
    form.title.trim() && form.summary.trim() && !validateContentBody(form),
  );

  // 切换类型时按新类型能力重置正文与格式，避免残留不合规值
  const handleTypeChange = (nextType: ContentFormState["type"]) => {
    const nextAllowsBody = typeAllowsBody(nextType);
    const nextFormats = CONTENT_TYPE_BODY_FORMATS[nextType];
    setForm((prev) => ({
      ...prev,
      type: nextType,
      bodyFormat: nextAllowsBody
        ? nextFormats.includes(
            prev.bodyFormat as (typeof nextFormats)[number],
          )
          ? prev.bodyFormat
          : defaultBodyFormat(nextType)
        : "",
      body: nextAllowsBody ? prev.body : "",
    }));
  };

  const handleSubmit = React.useCallback(() => {
    const referenced = pendingUploadsRef.current.filter((item) =>
      form.body.includes(item.placeholderUrl),
    );
    onSave(form, referenced);
  }, [form, onSave]);

  return (
    <>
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
          {steps.map((item, index) => {
            const active = step === item.id;
            const done = index < steps.findIndex((s) => s.id === step);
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
                {index < steps.length - 1 ? (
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
                    handleTypeChange(value as ContentFormState["type"])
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
              <div className="space-y-2">
                <label className="text-sm font-medium">标签</label>
                <ContentTagPicker
                  tree={tagTreeData}
                  onTreeChange={setTagTreeData}
                  value={form.tagIds}
                  onChange={(tagIds) => update("tagIds", tagIds)}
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
                      {bodyFormats.map((format) => (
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
                      onImageUpload={
                        canManageAttachments ? handleImageUpload : undefined
                      }
                    />
                  ) : form.bodyFormat === "HTML" ? (
                    <RichTextEditor
                      value={form.body}
                      onChange={(body) => update("body", body)}
                      className="h-full min-h-80"
                      placeholder="输入或粘贴 HTML 内容…"
                      onImageUpload={
                        canManageAttachments ? handleImageUpload : undefined
                      }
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
              {allowsBody ? (
                <Button onClick={() => setStep("body")}>下一步</Button>
              ) : (
                <Permission resource={saveResource}>
                  <Button onClick={handleSubmit} disabled={saving || !canSubmit}>
                    {saving ? "保存中…" : "保存"}
                  </Button>
                </Permission>
              )}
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
              <Permission resource={saveResource}>
                <Button onClick={handleSubmit} disabled={saving || !canSubmit}>
                  {saving ? "保存中…" : "保存"}
                </Button>
              </Permission>
            </>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
    </>
  );
}