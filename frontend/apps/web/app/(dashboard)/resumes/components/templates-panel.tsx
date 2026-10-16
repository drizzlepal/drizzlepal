"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { Input } from "@workspace/ui/components/input";
import { Label } from "@workspace/ui/components/label";
import { Textarea } from "@workspace/ui/components/textarea";
import { ColorPicker } from "@workspace/ui/components/color-picker";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import { useConfirm } from "@workspace/ui/components/confirm";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Pagination } from "@workspace/ui/components/pagination";
import { LayoutTemplate, Lock, Pencil, Plus, Trash2 } from "lucide-react";
import {
  EMPTY_TEMPLATE_FORM,
  toTemplateFormState,
  toTemplatePayload,
  validateTemplateForm,
} from "@workspace/domains-resume/application";
import type { TemplateFormState } from "@workspace/domains-resume/application";
import { TEMPLATE_SECTIONS, TEMPLATE_SECTION_LABELS } from "@workspace/domains-resume/domain";
import { createTemplate, deleteTemplate, updateTemplate } from "@/lib/resume-api";
import type { TemplateItem } from "@/lib/resume-api";

interface TemplatesPanelProps {
  templates: TemplateItem[];
  loading: boolean;
  refresh: () => void;
}

export function TemplatesPanel({ templates, loading, refresh }: TemplatesPanelProps) {
  const { confirm, ConfirmDialog } = useConfirm();
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [saving, setSaving] = React.useState(false);
  const [editing, setEditing] = React.useState<TemplateItem | null>(null);
  const [form, setForm] = React.useState<TemplateFormState>(EMPTY_TEMPLATE_FORM);
  const [keyword, setKeyword] = React.useState("");
  const [currentPage, setCurrentPage] = React.useState(1);
  const [pageSize, setPageSize] = React.useState(10);

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_TEMPLATE_FORM);
    setDialogOpen(true);
  };

  const filteredTemplates = React.useMemo(() => {
    const kw = keyword.trim().toLowerCase();
    if (!kw) return templates;
    return templates.filter(
      (item) =>
        item.name.toLowerCase().includes(kw) ||
        (item.description || "").toLowerCase().includes(kw),
    );
  }, [keyword, templates]);

  const paginatedTemplates = React.useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filteredTemplates.slice(start, start + pageSize);
  }, [filteredTemplates, currentPage, pageSize]);

  const openEdit = (template: TemplateItem) => {
    setEditing(template);
    setForm(toTemplateFormState(template));
    setDialogOpen(true);
  };

  const update = <K extends keyof TemplateFormState>(key: K, value: TemplateFormState[K]) =>
    setForm((prev) => ({ ...prev, [key]: value }));

  const toggleSection = (section: string, checked: boolean) => {
    const current = form.layout.sections;
    update("layout", {
      ...form.layout,
      sections: checked
        ? [...current, section]
        : current.filter((item) => item !== section),
    });
  };

  const handleSave = async () => {
    const error = validateTemplateForm(form);
    if (error) {
      toast.error(error);
      return;
    }
    setSaving(true);
    try {
      const payload = toTemplatePayload(form);
      if (editing) {
        await updateTemplate(editing.id, payload);
        toast.success("模板已更新");
      } else {
        await createTemplate(payload);
        toast.success("模板已创建");
      }
      setDialogOpen(false);
      refresh();
    } catch (err) {
      toast.error("保存失败", { description: getErrorMessage(err, "请稍后重试") });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (template: TemplateItem) => {
    const ok = await confirm({
      title: "删除模板",
      description: `确定要删除模板「${template.name}」吗？使用该模板的简历将回退为无模板。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    try {
      await deleteTemplate(template.id);
      toast.success("模板已删除");
      refresh();
    } catch (error) {
      toast.error("删除失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  };

  const sectionHint = form.layout.sections
    .map((item) => TEMPLATE_SECTION_LABELS[item] ?? item)
    .join(" → ");

  return (
    <div className="flex h-full min-h-0 flex-col gap-4 p-4">
      <AdminToolbar
        title="简历模板"
        description={`共 ${templates.length} 个模板，模板决定简历预览的配色与章节顺序`}
        keyword={keyword}
        onKeywordChange={setKeyword}
        onCreate={openCreate}
        createLabel="新建模板"
      />

      <div className="min-h-0 flex-1">
        <Table containerClassName="h-full" className={filteredTemplates.length === 0 ? "h-full" : undefined}>
          <TableHeader>
            <TableRow>
              <TableHead>模板名称</TableHead>
              <TableHead>说明</TableHead>
              <TableHead>主色</TableHead>
              <TableHead>章节顺序</TableHead>
              <TableHead>来源</TableHead>
              <TableHead className="w-28 text-right">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <DataTableState
              loading={loading}
              isEmpty={filteredTemplates.length === 0}
              colSpan={6}
              emptyTitle="还没有模板"
              emptyDescription="内置模板与自定义模板都会显示在这里"
              emptyIcon={<LayoutTemplate className="h-10 w-10" />}
            >
              {filteredTemplates.map((template) => {
                let accent = "#2563eb";
                let sections: string[] = [];
                try {
                  const parsed = JSON.parse(template.layout) as {
                    accentColor?: string;
                    sections?: string[];
                  };
                  if (parsed.accentColor) accent = parsed.accentColor;
                  if (Array.isArray(parsed.sections)) sections = parsed.sections;
                } catch {
                  // 忽略非法 layout，展示默认值
                }
                return (
                  <TableRow key={template.id}>
                    <TableCell className="font-medium">{template.name}</TableCell>
                    <TableCell className="max-w-64 truncate text-muted-foreground">
                      {template.description || "-"}
                    </TableCell>
                    <TableCell>
                      <span className="flex items-center gap-2">
                        <span
                          className="h-3.5 w-3.5 rounded-full border border-border/60"
                          style={{ backgroundColor: accent }}
                        />
                        <span className="text-dp-xs text-muted-foreground">{accent}</span>
                      </span>
                    </TableCell>
                    <TableCell className="text-muted-foreground">
                      {sections.map((item) => TEMPLATE_SECTION_LABELS[item] ?? item).join(" → ") ||
                        "-"}
                    </TableCell>
                    <TableCell>
                      {template.builtin ? (
                        <Badge variant="secondary">
                          <Lock className="h-3 w-3" />
                          内置
                        </Badge>
                      ) : (
                        <Badge variant="outline">自定义</Badge>
                      )}
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="flex justify-end gap-1">
                        <TableRowAction
                          icon={<Pencil />}
                          label={template.builtin ? "内置模板不可编辑" : "编辑"}
                          tooltip={template.builtin ? "内置模板不可编辑" : "编辑"}
                          disabled={template.builtin}
                          onClick={() => openEdit(template)}
                        />
                        <TableRowAction
                          icon={<Trash2 />}
                          label={template.builtin ? "内置模板不可删除" : "删除"}
                          tooltip={template.builtin ? "内置模板不可删除" : "删除"}
                          disabled={template.builtin}
                          onClick={() => handleDelete(template)}
                        />
                      </div>
                    </TableCell>
                  </TableRow>
                );
              })}
            </DataTableState>
          </TableBody>
        </Table>
      </div>

      <div className="flex items-center justify-between gap-4 shrink-0">
        <p className="text-dp-sm text-muted-foreground">
          共 {filteredTemplates.length} 个模板
        </p>
        <Pagination
          className="shrink-0"
          total={filteredTemplates.length}
          page={currentPage}
          pageSize={pageSize}
          onPageChange={setCurrentPage}
          onPageSizeChange={(nextSize) => {
            setPageSize(nextSize);
            setCurrentPage(1);
          }}
        />
      </div>

      <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>{editing ? "编辑模板" : "新建模板"}</DialogTitle>
            <DialogDescription>
              {editing
                ? `修改模板「${editing.name}」`
                : "配置主色与章节顺序，简历预览按此渲染"}
            </DialogDescription>
          </DialogHeader>

          <div className="grid gap-4">
            <div className="space-y-2">
              <Label htmlFor="template-name">模板名称 *</Label>
              <Input
                id="template-name"
                value={form.name}
                onChange={(e) => update("name", e.target.value)}
                placeholder="如：极简蓝"
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="template-desc">说明</Label>
              <Textarea
                id="template-desc"
                value={form.description}
                onChange={(e) => update("description", e.target.value)}
                placeholder="模板适用场景"
                rows={2}
              />
            </div>

            <div className="space-y-2">
              <Label>主色</Label>
              <ColorPicker
                value={form.layout.accentColor}
                onChange={(color) =>
                  update("layout", { ...form.layout, accentColor: color })
                }
                previewLabel="简历主色"
              />
            </div>

            <div className="space-y-2">
              <Label>章节（勾选参与渲染的章节）</Label>
              <div className="grid grid-cols-2 gap-2">
                {TEMPLATE_SECTIONS.map((section) => (
                  <label
                    key={section}
                    className="flex cursor-pointer items-center gap-2 rounded-dp-md border border-border/60 px-3 py-2 text-dp-sm"
                  >
                    <Checkbox
                      checked={form.layout.sections.includes(section)}
                      onCheckedChange={(checked) => toggleSection(section, checked === true)}
                    />
                    {TEMPLATE_SECTION_LABELS[section]}
                  </label>
                ))}
              </div>
              <p className="text-dp-xs text-muted-foreground">
                渲染顺序按勾选先后：{sectionHint || "未选择章节"}
              </p>
            </div>

            <label className="flex cursor-pointer items-center gap-2 text-dp-sm">
              <Checkbox
                checked={form.layout.showPhoto}
                onCheckedChange={(checked) =>
                  update("layout", { ...form.layout, showPhoto: checked === true })
                }
              />
              显示头像占位
            </label>
          </div>

          <DialogFooter>
            <DialogFooterActions
              onCancel={() => setDialogOpen(false)}
              onSave={handleSave}
              saving={saving}
              canSubmit={validateTemplateForm(form) === null}
              saveLabel={editing ? "保存修改" : "创建模板"}
            />
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <ConfirmDialog />
    </div>
  );
}
