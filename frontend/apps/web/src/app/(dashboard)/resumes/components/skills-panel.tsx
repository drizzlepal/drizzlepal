"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Label } from "@workspace/ui/components/label";
import { Textarea } from "@workspace/ui/components/textarea";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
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
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import { useConfirm } from "@workspace/ui/components/confirm";
import { BookOpen, Pencil, Trash2 } from "lucide-react";
import {
  EMPTY_SKILL_FORM,
  toSkillFormState,
  toSkillPayload,
  validateSkillForm,
} from "@workspace/domains-resume/application";
import type { SkillFormState } from "@workspace/domains-resume/application";
import { PROFICIENCY_LEVELS, PROFICIENCY_LABELS } from "@workspace/domains-resume/domain";
import { createSkill, deleteSkill, updateSkill } from "@/lib/client/apis/resume-api";
import type { SkillItem, KnowledgeItem } from "@/lib/client/apis/resume-api";

interface SkillsPanelProps {
  skills: SkillItem[];
  knowledge: KnowledgeItem[];
  loading: boolean;
  refresh: () => void;
}

export function SkillsPanel({ skills, knowledge, loading, refresh }: SkillsPanelProps) {
  const { confirm, ConfirmDialog } = useConfirm();
  const [keyword, setKeyword] = React.useState("");
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [saving, setSaving] = React.useState(false);
  const [editing, setEditing] = React.useState<SkillItem | null>(null);
  const [form, setForm] = React.useState<SkillFormState>(EMPTY_SKILL_FORM);
  const [knowledgeTarget, setKnowledgeTarget] = React.useState<SkillItem | null>(null);
  const [currentPage, setCurrentPage] = React.useState(1);
  const [pageSize, setPageSize] = React.useState(10);

  const filtered = React.useMemo(() => {
    const kw = keyword.trim().toLowerCase();
    if (!kw) return skills;
    return skills.filter(
      (item) =>
        item.name.toLowerCase().includes(kw) ||
        item.category.toLowerCase().includes(kw) ||
        item.description.toLowerCase().includes(kw),
    );
  }, [keyword, skills]);

  const paginated = React.useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filtered.slice(start, start + pageSize);
  }, [filtered, currentPage, pageSize]);

  const categories = React.useMemo(
    () => Array.from(new Set(skills.map((s) => s.category).filter(Boolean))),
    [skills],
  );

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_SKILL_FORM);
    setDialogOpen(true);
  };

  const openEdit = (skill: SkillItem) => {
    setEditing(skill);
    setForm(toSkillFormState(skill));
    setDialogOpen(true);
  };

  const update = <K extends keyof SkillFormState>(key: K, value: SkillFormState[K]) =>
    setForm((prev) => ({ ...prev, [key]: value }));

  const handleSave = async () => {
    const error = validateSkillForm(form);
    if (error) {
      toast.error(error);
      return;
    }
    setSaving(true);
    try {
      const payload = toSkillPayload(form);
      if (editing) {
        await updateSkill(editing.id, payload);
        toast.success("技能已更新");
      } else {
        await createSkill(payload);
        toast.success("技能已创建");
      }
      setDialogOpen(false);
      refresh();
    } catch (err) {
      toast.error("保存失败", { description: getErrorMessage(err, "请稍后重试") });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (skill: SkillItem) => {
    const linked = knowledge.filter((item) => item.skillIds.includes(skill.id)).length;
    const ok = await confirm({
      title: "删除技能",
      description: `确定要删除技能「${skill.name}」吗？${
        linked > 0 ? `同时将解除与 ${linked} 条知识的关联。` : ""
      }此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    try {
      await deleteSkill(skill.id);
      toast.success("技能已删除");
      refresh();
    } catch (error) {
      toast.error("删除失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  };

  return (
    <div className="flex h-full min-h-0 flex-col gap-4 p-4">
      <AdminToolbar
        title="技能管理"
        description={`共 ${skills.length} 项技能，分类与熟练度用于简历技能清单`}
        keyword={keyword}
        onKeywordChange={setKeyword}
        onCreate={openCreate}
        createLabel="新建技能"
        extra={
          categories.length > 0 ? (
            <div className="hidden items-center gap-1.5 lg:flex">
              {categories.slice(0, 6).map((category) => (
                <Badge key={category} variant="outline">
                  {category}
                </Badge>
              ))}
            </div>
          ) : null
        }
      />

      <div className="flex items-center justify-between gap-4">
        <p className="text-dp-sm text-muted-foreground">
          共 {filtered.length} 项技能
        </p>
        <Pagination
          className="flex-1"
          total={filtered.length}
          page={currentPage}
          pageSize={pageSize}
          onPageChange={setCurrentPage}
          onPageSizeChange={(nextSize) => {
            setPageSize(nextSize);
            setCurrentPage(1);
          }}
        />
      </div>

      <div className="min-h-0 flex-1">
        <Table containerClassName="h-full" className={filtered.length === 0 ? "h-full" : undefined}>
          <TableHeader>
            <TableRow>
              <TableHead>技能名称</TableHead>
              <TableHead>分类</TableHead>
              <TableHead>熟练度</TableHead>
              <TableHead>年限</TableHead>
              <TableHead>关联知识</TableHead>
              <TableHead>描述</TableHead>
              <TableHead className="w-28 text-right">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <DataTableState
              loading={loading}
              isEmpty={filtered.length === 0}
              colSpan={7}
              emptyTitle="还没有技能"
              emptyDescription="点击右上角「新建技能」录入你的第一项技能"
              emptyIcon={<BookOpen className="h-10 w-10" />}
            >
              {paginated.map((skill) => (
                <TableRow key={skill.id}>
                  <TableCell className="font-medium">{skill.name}</TableCell>
                  <TableCell>
                    {skill.category ? (
                      <Badge variant="outline">{skill.category}</Badge>
                    ) : (
                      <span className="text-muted-foreground">-</span>
                    )}
                  </TableCell>
                  <TableCell>
                    <Badge variant="secondary">
                      {PROFICIENCY_LABELS[skill.proficiency] ?? skill.proficiency}
                    </Badge>
                  </TableCell>
                  <TableCell>{skill.years > 0 ? `${skill.years} 年` : "-"}</TableCell>
                  <TableCell>
                    <Button
                      variant="ghost"
                      size="sm"
                      className="h-7 px-2"
                      onClick={() => setKnowledgeTarget(skill)}
                    >
                      {skill.knowledgeIds.length} 条
                    </Button>
                  </TableCell>
                  <TableCell className="max-w-56 truncate text-muted-foreground">
                    {skill.description || "-"}
                  </TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <TableRowAction
                        icon={<Pencil />}
                        label="编辑"
                        tooltip="编辑"
                        onClick={() => openEdit(skill)}
                      />
                      <TableRowAction
                        icon={<Trash2 />}
                        label="删除"
                        tooltip="删除"
                        onClick={() => handleDelete(skill)}
                      />
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </DataTableState>
          </TableBody>
        </Table>
      </div>

      <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>{editing ? "编辑技能" : "新建技能"}</DialogTitle>
            <DialogDescription>
              {editing ? `修改技能「${editing.name}」` : "录入技能名称、分类与熟练度"}
            </DialogDescription>
          </DialogHeader>

          <div className="grid gap-4">
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label htmlFor="skill-name">技能名称 *</Label>
                <Input
                  id="skill-name"
                  value={form.name}
                  onChange={(e) => update("name", e.target.value)}
                  placeholder="如：Java"
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="skill-category">分类</Label>
                <Input
                  id="skill-category"
                  value={form.category}
                  onChange={(e) => update("category", e.target.value)}
                  placeholder="如：编程语言"
                  list="skill-categories"
                />
                <datalist id="skill-categories">
                  {categories.map((category) => (
                    <option key={category} value={category} />
                  ))}
                </datalist>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label>熟练度</Label>
                <Select
                  value={String(form.proficiency)}
                  onValueChange={(value) => update("proficiency", Number(value))}
                >
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {PROFICIENCY_LEVELS.map((level) => (
                      <SelectItem key={level} value={String(level)}>
                        {level} - {PROFICIENCY_LABELS[level]}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <Label htmlFor="skill-years">年限</Label>
                <Input
                  id="skill-years"
                  type="number"
                  min={0}
                  max={50}
                  value={form.years}
                  onChange={(e) => update("years", Number(e.target.value) || 0)}
                />
              </div>
            </div>

            <div className="space-y-2">
              <Label htmlFor="skill-description">描述</Label>
              <Textarea
                id="skill-description"
                value={form.description}
                onChange={(e) => update("description", e.target.value)}
                placeholder="简要说明掌握程度与应用场景"
                rows={3}
              />
            </div>
          </div>

          <DialogFooter>
            <DialogFooterActions
              onCancel={() => setDialogOpen(false)}
              onSave={handleSave}
              saving={saving}
              canSubmit={validateSkillForm(form) === null}
              saveLabel={editing ? "保存修改" : "创建技能"}
            />
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <Dialog open={Boolean(knowledgeTarget)} onOpenChange={(open) => !open && setKnowledgeTarget(null)}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>关联知识 · {knowledgeTarget?.name}</DialogTitle>
            <DialogDescription>该技能关联的知识库条目（在知识库页签维护）</DialogDescription>
          </DialogHeader>
          <div className="max-h-[50vh] overflow-y-auto">
            {knowledgeTarget && knowledgeTarget.knowledgeIds.length === 0 ? (
              <p className="py-6 text-center text-dp-sm text-muted-foreground">
                暂无关联知识，可到「知识库」页签创建并勾选本技能
              </p>
            ) : (
              <ul className="flex flex-col gap-1.5">
                {knowledgeTarget &&
                  knowledgeTarget.knowledgeIds.map((id) => {
                    const entry = knowledge.find((item) => item.id === id);
                    return (
                      <li
                        key={id}
                        className="rounded-dp-md border border-border/60 px-3 py-2"
                      >
                        <p className="text-dp-sm font-medium">{entry?.title ?? id}</p>
                        {entry?.summary && (
                          <p className="mt-0.5 text-dp-xs text-muted-foreground">
                            {entry.summary}
                          </p>
                        )}
                      </li>
                    );
                  })}
              </ul>
            )}
          </div>
        </DialogContent>
      </Dialog>

      <ConfirmDialog />
    </div>
  );
}
