"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Badge } from "@workspace/ui/components/badge";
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
import { MultiSelect } from "@workspace/ui/components/multi-select";
import { useConfirm } from "@workspace/ui/components/confirm";
import { NotebookPen, Pencil, Trash2 } from "lucide-react";
import {
  EMPTY_KNOWLEDGE_FORM,
  toKnowledgeFormState,
  toKnowledgePayload,
  validateKnowledgeForm,
} from "@workspace/domains-resume/application";
import type { KnowledgeFormState } from "@workspace/domains-resume/application";
import { KNOWLEDGE_BODY_FORMATS, KNOWLEDGE_BODY_FORMAT_LABELS } from "@workspace/domains-resume/domain";
import { createKnowledge, deleteKnowledge, updateKnowledge } from "@/lib/client/apis/resume-api";
import type { KnowledgeItem, SkillItem } from "@/lib/client/apis/resume-api";

interface KnowledgePanelProps {
  knowledge: KnowledgeItem[];
  skills: SkillItem[];
  loading: boolean;
  refresh: () => void;
}

export function KnowledgePanel({ knowledge, skills, loading, refresh }: KnowledgePanelProps) {
  const { confirm, ConfirmDialog } = useConfirm();
  const [keyword, setKeyword] = React.useState("");
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [saving, setSaving] = React.useState(false);
  const [editing, setEditing] = React.useState<KnowledgeItem | null>(null);
  const [form, setForm] = React.useState<KnowledgeFormState>(EMPTY_KNOWLEDGE_FORM);
  const [currentPage, setCurrentPage] = React.useState(1);
  const [pageSize, setPageSize] = React.useState(10);

  const filtered = React.useMemo(() => {
    const kw = keyword.trim().toLowerCase();
    if (!kw) return knowledge;
    return knowledge.filter(
      (item) =>
        item.title.toLowerCase().includes(kw) ||
        item.summary.toLowerCase().includes(kw) ||
        item.body.toLowerCase().includes(kw),
    );
  }, [keyword, knowledge]);

  const paginated = React.useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filtered.slice(start, start + pageSize);
  }, [filtered, currentPage, pageSize]);

  const skillOptions = React.useMemo(
    () => skills.map((skill) => ({ value: skill.id, label: skill.name })),
    [skills],
  );

  const skillNameOf = React.useCallback(
    (id: string) => skills.find((skill) => skill.id === id)?.name ?? id,
    [skills],
  );

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_KNOWLEDGE_FORM);
    setDialogOpen(true);
  };

  const openEdit = (entry: KnowledgeItem) => {
    setEditing(entry);
    setForm(toKnowledgeFormState(entry));
    setDialogOpen(true);
  };

  const update = <K extends keyof KnowledgeFormState>(key: K, value: KnowledgeFormState[K]) =>
    setForm((prev) => ({ ...prev, [key]: value }));

  const handleSave = async () => {
    const error = validateKnowledgeForm(form);
    if (error) {
      toast.error(error);
      return;
    }
    setSaving(true);
    try {
      const payload = toKnowledgePayload(form);
      if (editing) {
        await updateKnowledge(editing.id, payload);
        toast.success("知识条目已更新");
      } else {
        await createKnowledge(payload);
        toast.success("知识条目已创建");
      }
      setDialogOpen(false);
      refresh();
    } catch (err) {
      toast.error("保存失败", { description: getErrorMessage(err, "请稍后重试") });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (entry: KnowledgeItem) => {
    const ok = await confirm({
      title: "删除知识条目",
      description: `确定要删除「${entry.title}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    try {
      await deleteKnowledge(entry.id);
      toast.success("知识条目已删除");
      refresh();
    } catch (error) {
      toast.error("删除失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  };

  return (
    <div className="flex h-full min-h-0 flex-col gap-4 p-4">
      <AdminToolbar
        title="知识库"
        description={`共 ${knowledge.length} 条知识，可关联到技能形成知识体系`}
        keyword={keyword}
        onKeywordChange={setKeyword}
        onCreate={openCreate}
        createLabel="新建知识"
      />

      <div className="flex items-center justify-between gap-4">
        <p className="text-dp-sm text-muted-foreground">
          共 {filtered.length} 条知识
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
              <TableHead>标题</TableHead>
              <TableHead>摘要</TableHead>
              <TableHead>格式</TableHead>
              <TableHead>关联技能</TableHead>
              <TableHead>创建时间</TableHead>
              <TableHead className="w-28 text-right">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <DataTableState
              loading={loading}
              isEmpty={filtered.length === 0}
              colSpan={6}
              emptyTitle="知识库还是空的"
              emptyDescription="沉淀你的技术知识，并关联到对应技能"
              emptyIcon={<NotebookPen className="h-10 w-10" />}
            >
              {paginated.map((entry) => (
                <TableRow key={entry.id}>
                  <TableCell className="font-medium">{entry.title}</TableCell>
                  <TableCell className="max-w-64 truncate text-muted-foreground">
                    {entry.summary || "-"}
                  </TableCell>
                  <TableCell>
                    <Badge variant="outline">
                      {KNOWLEDGE_BODY_FORMAT_LABELS[entry.bodyFormat] ?? entry.bodyFormat}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <div className="flex flex-wrap gap-1">
                      {entry.skillIds.length === 0 ? (
                        <span className="text-muted-foreground">-</span>
                      ) : (
                        entry.skillIds.map((id) => (
                          <Badge key={id} variant="secondary">
                            {skillNameOf(id)}
                          </Badge>
                        ))
                      )}
                    </div>
                  </TableCell>
                  <TableCell className="text-muted-foreground">
                    {entry.createdAt ? entry.createdAt.replace("T", " ").slice(0, 16) : "-"}
                  </TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <TableRowAction
                        icon={<Pencil />}
                        label="编辑"
                        tooltip="编辑"
                        onClick={() => openEdit(entry)}
                      />
                      <TableRowAction
                        icon={<Trash2 />}
                        label="删除"
                        tooltip="删除"
                        onClick={() => handleDelete(entry)}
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
        <DialogContent className="sm:max-w-2xl">
          <DialogHeader>
            <DialogTitle>{editing ? "编辑知识条目" : "新建知识条目"}</DialogTitle>
            <DialogDescription>
              {editing ? `修改「${editing.title}」` : "记录知识内容并关联技能"}
            </DialogDescription>
          </DialogHeader>

          <div className="grid max-h-[60vh] gap-4 overflow-y-auto">
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label htmlFor="knowledge-title">标题 *</Label>
                <Input
                  id="knowledge-title"
                  value={form.title}
                  onChange={(e) => update("title", e.target.value)}
                  placeholder="如：JVM 垃圾回收机制"
                />
              </div>
              <div className="space-y-2">
                <Label>正文格式</Label>
                <Select
                  value={form.bodyFormat}
                  onValueChange={(value) => update("bodyFormat", value)}
                >
                  <SelectTrigger>
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {KNOWLEDGE_BODY_FORMATS.map((format) => (
                      <SelectItem key={format} value={format}>
                        {KNOWLEDGE_BODY_FORMAT_LABELS[format]}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
            </div>

            <div className="space-y-2">
              <Label htmlFor="knowledge-summary">摘要</Label>
              <Input
                id="knowledge-summary"
                value={form.summary}
                onChange={(e) => update("summary", e.target.value)}
                placeholder="一句话概括"
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="knowledge-body">正文</Label>
              <Textarea
                id="knowledge-body"
                value={form.body}
                onChange={(e) => update("body", e.target.value)}
                placeholder={"支持 Markdown：\n## 要点\n- ..."}
                rows={8}
              />
            </div>

            <div className="space-y-2">
              <Label>关联技能</Label>
              <MultiSelect
                value={form.skillIds}
                onValueChange={(value) => update("skillIds", value)}
                options={skillOptions}
                placeholder="选择关联的技能…"
              />
              {skills.length === 0 && (
                <p className="text-dp-xs text-muted-foreground">
                  还没有技能，先到「技能管理」创建
                </p>
              )}
            </div>
          </div>

          <DialogFooter>
            <DialogFooterActions
              onCancel={() => setDialogOpen(false)}
              onSave={handleSave}
              saving={saving}
              canSubmit={validateKnowledgeForm(form) === null}
              saveLabel={editing ? "保存修改" : "创建知识"}
            />
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <ConfirmDialog />
    </div>
  );
}
