"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { Label } from "@workspace/ui/components/label";
import { Textarea } from "@workspace/ui/components/textarea";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import {
  EMPTY_RESUME_FORM,
  toResumeFormState,
  toResumePayload,
  validateResumeForm,
} from "@workspace/domains-resume/application";
import type { ResumeFormState } from "@workspace/domains-resume/application";
import { createResume, updateResume } from "@/lib/client/apis/resume-api";
import type { Resume, TemplateItem } from "@/lib/client/apis/resume-api";

interface ResumeFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: Resume | null;
  templates: TemplateItem[];
  saving: boolean;
  setSaving: (saving: boolean) => void;
  onSaved: () => void;
}

export function ResumeFormDialog({
  open,
  onOpenChange,
  editing,
  templates,
  saving,
  setSaving,
  onSaved,
}: ResumeFormDialogProps) {
  const [form, setForm] = React.useState<ResumeFormState>(EMPTY_RESUME_FORM);

  React.useEffect(() => {
    if (open) {
      setForm(editing ? toResumeFormState(editing) : EMPTY_RESUME_FORM);
    }
  }, [editing, open]);

  const update = <K extends keyof ResumeFormState>(key: K, value: ResumeFormState[K]) =>
    setForm((prev) => ({ ...prev, [key]: value }));

  const updateProfile = (key: keyof ResumeFormState["profile"], value: string) =>
    setForm((prev) => ({ ...prev, profile: { ...prev.profile, [key]: value } }));

  const canSubmit = validateResumeForm(form) === null;

  const handleSave = async () => {
    const error = validateResumeForm(form);
    if (error) {
      toast.error(error);
      return;
    }
    setSaving(true);
    try {
      const payload = toResumePayload(form);
      if (editing) {
        await updateResume(editing.id, payload);
        toast.success("简历已更新");
      } else {
        await createResume(payload);
        toast.success("简历已创建，可在列表中组装技能与项目");
      }
      onSaved();
    } catch (err) {
      toast.error("保存失败", { description: getErrorMessage(err, "请稍后重试") });
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑简历" : "新建简历"}</DialogTitle>
          <DialogDescription>
            {editing ? `修改简历「${editing.name}」` : "填写简历基础信息与个人概况"}
          </DialogDescription>
        </DialogHeader>

        <div className="grid max-h-[60vh] gap-4 overflow-y-auto">
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <Label htmlFor="resume-name">简历名称 *</Label>
              <Input
                id="resume-name"
                value={form.name}
                onChange={(e) => update("name", e.target.value)}
                placeholder="如：2026 后端工程师简历"
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="resume-target">目标职位</Label>
              <Input
                id="resume-target"
                value={form.targetPosition}
                onChange={(e) => update("targetPosition", e.target.value)}
                placeholder="如：Java 后端工程师"
              />
            </div>
          </div>

          <div className="space-y-2">
            <Label>简历模板</Label>
            <Select
              value={form.templateId || "NONE"}
              onValueChange={(value) => update("templateId", value === "NONE" ? "" : value)}
            >
              <SelectTrigger>
                <SelectValue placeholder="选择模板（可留空）" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="NONE">不使用模板</SelectItem>
                {templates.map((template) => (
                  <SelectItem key={template.id} value={template.id}>
                    {template.name}
                    {template.builtin ? "（内置）" : ""}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <Label htmlFor="profile-name">姓名</Label>
              <Input
                id="profile-name"
                value={form.profile.fullName}
                onChange={(e) => updateProfile("fullName", e.target.value)}
                placeholder="张三"
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="profile-phone">电话</Label>
              <Input
                id="profile-phone"
                value={form.profile.phone}
                onChange={(e) => updateProfile("phone", e.target.value)}
                placeholder="13800000000"
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="profile-email">邮箱</Label>
              <Input
                id="profile-email"
                value={form.profile.email}
                onChange={(e) => updateProfile("email", e.target.value)}
                placeholder="you@example.com"
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="profile-location">所在城市</Label>
              <Input
                id="profile-location"
                value={form.profile.location}
                onChange={(e) => updateProfile("location", e.target.value)}
                placeholder="上海"
              />
            </div>
          </div>

          <div className="space-y-2">
            <Label htmlFor="profile-educations">教育背景</Label>
            <Textarea
              id="profile-educations"
              value={form.profile.educations}
              onChange={(e) => updateProfile("educations", e.target.value)}
              placeholder={"XX大学 · 计算机科学与技术 · 本科 · 2018-09 ~ 2022-06"}
              rows={2}
            />
          </div>

          <div className="space-y-2">
            <Label htmlFor="profile-summary">自我评价</Label>
            <Textarea
              id="profile-summary"
              value={form.profile.summary}
              onChange={(e) => updateProfile("summary", e.target.value)}
              placeholder="简要描述你的优势与方向"
              rows={3}
            />
          </div>
        </div>

        <DialogFooter>
          <DialogFooterActions
            onCancel={() => onOpenChange(false)}
            onSave={handleSave}
            saving={saving}
            canSubmit={canSubmit}
            saveLabel={editing ? "保存修改" : "创建简历"}
          />
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
