"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Badge } from "@workspace/ui/components/badge";
import { Pagination } from "@workspace/ui/components/pagination";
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
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { useConfirm } from "@workspace/ui/components/confirm";
import { ClipboardList, Layers as LayersIcon, Pencil, Eye, Trash2, CircleCheck, RotateCcw } from "lucide-react";
import {
  RESUME_STATUSES,
  RESUME_STATUS_LABELS,
} from "@workspace/domains-resume/domain";
import type { ResumeStatus } from "@workspace/domains-resume/domain";
import {
  deleteResume,
  updateResume,
} from "@/lib/client/apis/resume-api";
import type { Resume, SkillItem, ProjectItem, TemplateItem } from "@/lib/client/apis/resume-api";
import { ResumeFormDialog } from "./resume-form-dialog";
import { ResumeAssembleDialog } from "./resume-assemble-dialog";
import { ResumePreviewDialog } from "./resume-preview-dialog";

interface ResumesPanelProps {
  records: Resume[];
  total: number;
  page: number;
  size: number;
  keyword: string;
  status: ResumeStatus | null;
  skills: SkillItem[];
  projects: ProjectItem[];
  templates: TemplateItem[];
  loading: boolean;
  refresh: () => void;
}

export function ResumesPanel({
  records,
  total,
  page,
  size,
  keyword,
  status,
  skills,
  projects,
  templates,
  loading,
  refresh,
}: ResumesPanelProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();
  const { confirm, ConfirmDialog } = useConfirm();

  const [keywordInput, setKeywordInput] = React.useState(keyword);
  const [formOpen, setFormOpen] = React.useState(false);
  const [formSaving, setFormSaving] = React.useState(false);
  const [editing, setEditing] = React.useState<Resume | null>(null);
  const [assembleTarget, setAssembleTarget] = React.useState<Resume | null>(null);
  const [previewTarget, setPreviewTarget] = React.useState<Resume | null>(null);

  React.useEffect(() => {
    setKeywordInput(keyword);
  }, [keyword]);

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const entries: Record<string, string | number | null> = {
        page: page === 1 ? null : page,
        size: size === 20 ? null : size,
        keyword: keyword || null,
        status: status || null,
        ...patch,
      };
      const params = new URLSearchParams();
      Object.entries(entries).forEach(([key, value]) => {
        if (value === null || value === "" || value === undefined) return;
        if (key === "page" && Number(value) === 1) return;
        params.set(key, String(value));
      });
      const query = params.toString();
      startTransition(() => {
        router.replace(query ? `${pathname}?${query}` : pathname, { scroll: false });
      });
    },
    [keyword, page, pathname, router, status],
  );

  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      if (keywordInput !== keyword) {
        updateParams({ keyword: keywordInput || null, page: 1 });
      }
    }, 400);
    return () => window.clearTimeout(timer);
  }, [keyword, keywordInput, updateParams]);

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setFormOpen(true);
  }, []);

  const openEdit = React.useCallback((resume: Resume) => {
    setEditing(resume);
    setFormOpen(true);
  }, []);

  const handleStatusToggle = async (resume: Resume) => {
    const next: ResumeStatus = resume.status === "DRAFT" ? "COMPLETED" : "DRAFT";
    try {
      await updateResume(resume.id, {
        name: resume.name,
        targetPosition: resume.targetPosition,
        templateId: resume.templateId,
        profile: resume.profile,
        status: next,
      });
      toast.success(next === "COMPLETED" ? "简历已标记完成" : "简历已转回草稿");
      refresh();
    } catch (error) {
      toast.error("状态更新失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  };

  const handleDelete = async (resume: Resume) => {
    const ok = await confirm({
      title: "删除简历",
      description: `确定要删除简历「${resume.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    try {
      await deleteResume(resume.id);
      toast.success("简历已删除");
      if (page > 1 && records.length === 1) {
        updateParams({ page: page - 1 });
      } else {
        refresh();
      }
    } catch (error) {
      toast.error("删除失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  };

  const handleSaved = () => {
    setFormOpen(false);
    refresh();
  };

  return (
    <div className="flex h-full min-h-0 flex-col gap-4 p-4">
      <AdminToolbar
        title="我的简历"
        description={`共 ${total} 份简历，选择模板并组装技能与项目经验`}
        keyword={keywordInput}
        onKeywordChange={setKeywordInput}
        onCreate={openCreate}
        createLabel="新建简历"
        extra={
          <Select
            value={status ?? "ALL"}
            onValueChange={(value) =>
              updateParams({ status: value === "ALL" ? null : value, page: 1 })
            }
          >
            <SelectTrigger size="sm" className="w-32">
              <SelectValue placeholder="状态" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="ALL">全部状态</SelectItem>
              {RESUME_STATUSES.map((item) => (
                <SelectItem key={item} value={item}>
                  {RESUME_STATUS_LABELS[item]}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        }
      />

      <div className="flex items-center justify-between gap-4">
        <p className="text-dp-sm text-muted-foreground">
          {resumeStatusHint(status)}
        </p>
        <Pagination
          className="flex-1"
          total={total}
          page={page}
          pageSize={size}
          onPageChange={(next) => updateParams({ page: next })}
          onPageSizeChange={(nextSize) => updateParams({ size: nextSize, page: 1 })}
        />
      </div>

      <div className="min-h-0 flex-1">
        <Table containerClassName="h-full" className={records.length === 0 ? "h-full" : undefined}>
          <TableHeader>
            <TableRow>
              <TableHead>简历名称</TableHead>
              <TableHead>目标职位</TableHead>
              <TableHead>状态</TableHead>
              <TableHead>模板</TableHead>
              <TableHead>技能</TableHead>
              <TableHead>项目</TableHead>
              <TableHead>创建时间</TableHead>
              <TableHead className="w-40 text-right">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <DataTableState
              loading={loading || isPending}
              isEmpty={records.length === 0}
              colSpan={8}
              emptyTitle="还没有简历"
              emptyDescription="点击右上角「新建简历」创建第一份简历"
              emptyIcon={<ClipboardList className="h-10 w-10" />}
            >
              {records.map((resume) => (
                <TableRow key={resume.id}>
                  <TableCell className="font-medium">{resume.name}</TableCell>
                  <TableCell className="text-muted-foreground">
                    {resume.targetPosition || "-"}
                  </TableCell>
                  <TableCell>
                    <Badge variant={resume.status === "COMPLETED" ? "default" : "secondary"}>
                      {RESUME_STATUS_LABELS[resume.status]}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-muted-foreground">
                    {resume.templateName || "-"}
                  </TableCell>
                  <TableCell>{resume.skills.length}</TableCell>
                  <TableCell>{resume.projects.length}</TableCell>
                  <TableCell className="text-muted-foreground">
                    {resume.createdAt ? resume.createdAt.replace("T", " ").slice(0, 16) : "-"}
                  </TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <TableRowAction
                        icon={
                          resume.status === "DRAFT" ? <CircleCheck /> : <RotateCcw />
                        }
                        label={resume.status === "DRAFT" ? "标记完成" : "转回草稿"}
                        tooltip={resume.status === "DRAFT" ? "标记完成" : "转回草稿"}
                        onClick={() => handleStatusToggle(resume)}
                      />
                      <TableRowAction
                        icon={<LayersIcon />}
                        label="组装"
                        tooltip="组装技能与项目"
                        onClick={() => setAssembleTarget(resume)}
                      />
                      <TableRowAction
                        icon={<Eye />}
                        label="预览"
                        tooltip="预览简历"
                        onClick={() => setPreviewTarget(resume)}
                      />
                      <TableRowAction
                        icon={<Pencil />}
                        label="编辑"
                        tooltip="编辑"
                        onClick={() => openEdit(resume)}
                      />
                      <TableRowAction
                        icon={<Trash2 />}
                        label="删除"
                        tooltip="删除"
                        onClick={() => handleDelete(resume)}
                      />
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </DataTableState>
          </TableBody>
        </Table>
      </div>

      <ResumeFormDialog
        open={formOpen}
        onOpenChange={setFormOpen}
        editing={editing}
        templates={templates}
        saving={formSaving}
        setSaving={setFormSaving}
        onSaved={handleSaved}
      />

      {assembleTarget && (
        <ResumeAssembleDialog
          resume={assembleTarget}
          skills={skills}
          projects={projects}
          onOpenChange={(open) => {
            if (!open) setAssembleTarget(null);
          }}
          onSaved={() => {
            setAssembleTarget(null);
            refresh();
          }}
        />
      )}

      {previewTarget && (
        <ResumePreviewDialog
          resume={previewTarget}
          templates={templates}
          onOpenChange={(open) => {
            if (!open) setPreviewTarget(null);
          }}
        />
      )}

      <ConfirmDialog />
    </div>
  );
}

function resumeStatusHint(status: ResumeStatus | null): string {
  if (status === "DRAFT") return "仅显示草稿简历";
  if (status === "COMPLETED") return "仅显示已完成简历";
  return "草稿与已完成简历";
}
