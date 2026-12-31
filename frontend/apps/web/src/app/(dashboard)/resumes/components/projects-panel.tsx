"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Checkbox } from "@workspace/ui/components/checkbox";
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
import { Briefcase, Pencil, Trash2 } from "lucide-react";
import {
  EMPTY_PROJECT_FORM,
  toProjectFormState,
  toProjectPayload,
  validateProjectForm,
} from "@workspace/domains-resume/application";
import type { ProjectFormState } from "@workspace/domains-resume/application";
import { projectPeriod } from "@workspace/domains-resume/domain";
import { createProject, deleteProject, updateProject } from "@/lib/client/apis/resume-api";
import type { ProjectItem } from "@/lib/client/apis/resume-api";

interface ProjectsPanelProps {
  projects: ProjectItem[];
  loading: boolean;
  refresh: () => void;
}

export function ProjectsPanel({ projects, loading, refresh }: ProjectsPanelProps) {
  const { confirm, ConfirmDialog } = useConfirm();
  const [keyword, setKeyword] = React.useState("");
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [saving, setSaving] = React.useState(false);
  const [editing, setEditing] = React.useState<ProjectItem | null>(null);
  const [form, setForm] = React.useState<ProjectFormState>(EMPTY_PROJECT_FORM);
  const [currentPage, setCurrentPage] = React.useState(1);
  const [pageSize, setPageSize] = React.useState(10);

  const filtered = React.useMemo(() => {
    const kw = keyword.trim().toLowerCase();
    if (!kw) return projects;
    return projects.filter(
      (item) =>
        item.name.toLowerCase().includes(kw) ||
        item.organization.toLowerCase().includes(kw) ||
        item.role.toLowerCase().includes(kw) ||
        item.techStack.toLowerCase().includes(kw),
    );
  }, [keyword, projects]);

  const paginated = React.useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filtered.slice(start, start + pageSize);
  }, [filtered, currentPage, pageSize]);

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_PROJECT_FORM);
    setDialogOpen(true);
  };

  const openEdit = (project: ProjectItem) => {
    setEditing(project);
    setForm(toProjectFormState(project));
    setDialogOpen(true);
  };

  const update = <K extends keyof ProjectFormState>(key: K, value: ProjectFormState[K]) =>
    setForm((prev) => ({ ...prev, [key]: value }));

  const handleSave = async () => {
    const error = validateProjectForm(form);
    if (error) {
      toast.error(error);
      return;
    }
    setSaving(true);
    try {
      const payload = toProjectPayload(form);
      if (editing) {
        await updateProject(editing.id, payload);
        toast.success("项目经验已更新");
      } else {
        await createProject(payload);
        toast.success("项目经验已创建");
      }
      setDialogOpen(false);
      refresh();
    } catch (err) {
      toast.error("保存失败", { description: getErrorMessage(err, "请稍后重试") });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (project: ProjectItem) => {
    const ok = await confirm({
      title: "删除项目经验",
      description: `确定要删除「${project.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    try {
      await deleteProject(project.id);
      toast.success("项目经验已删除");
      refresh();
    } catch (error) {
      toast.error("删除失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  };

  return (
    <div className="flex h-full min-h-0 flex-col gap-4 p-4">
      <AdminToolbar
        title="项目经验"
        description={`共 ${projects.length} 段项目经历，可在简历组装中按顺序展示`}
        keyword={keyword}
        onKeywordChange={setKeyword}
        onCreate={openCreate}
        createLabel="新建项目"
      />
      <div className="flex items-center justify-between gap-4">
        <p className="text-dp-sm text-muted-foreground">
          共 {filtered.length} 个项目经验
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
              <TableHead>项目名称</TableHead>
              <TableHead>组织</TableHead>
              <TableHead>角色</TableHead>
              <TableHead>周期</TableHead>
              <TableHead>技术栈</TableHead>
              <TableHead className="w-28 text-right">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <DataTableState
              loading={loading}
              isEmpty={filtered.length === 0}
              colSpan={6}
              emptyTitle="还没有项目经验"
              emptyDescription="点击右上角「新建项目」记录你的第一段项目经历"
              emptyIcon={<Briefcase className="h-10 w-10" />}
            >
              {filtered.map((project) => (
                <TableRow key={project.id}>
                  <TableCell className="font-medium">{project.name}</TableCell>
                  <TableCell className="text-muted-foreground">
                    {project.organization || "-"}
                  </TableCell>
                  <TableCell>{project.role || "-"}</TableCell>
                  <TableCell className="whitespace-nowrap text-muted-foreground">
                    {projectPeriod(project)}
                  </TableCell>
                  <TableCell className="max-w-56 truncate text-muted-foreground">
                    {project.techStack || "-"}
                  </TableCell>
                  <TableCell className="text-right">
                    <div className="flex justify-end gap-1">
                      <TableRowAction
                        icon={<Pencil />}
                        label="编辑"
                        tooltip="编辑"
                        onClick={() => openEdit(project)}
                      />
                      <TableRowAction
                        icon={<Trash2 />}
                        label="删除"
                        tooltip="删除"
                        onClick={() => handleDelete(project)}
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
            <DialogTitle>{editing ? "编辑项目经验" : "新建项目经验"}</DialogTitle>
            <DialogDescription>
              {editing ? `修改「${editing.name}」` : "记录项目背景、角色与成果"}
            </DialogDescription>
          </DialogHeader>

          <div className="grid max-h-[60vh] gap-4 overflow-y-auto">
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label htmlFor="project-name">项目名称 *</Label>
                <Input
                  id="project-name"
                  value={form.name}
                  onChange={(e) => update("name", e.target.value)}
                  placeholder="如：电商平台重构"
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="project-org">组织 / 公司</Label>
                <Input
                  id="project-org"
                  value={form.organization}
                  onChange={(e) => update("organization", e.target.value)}
                  placeholder="如：XX 科技"
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label htmlFor="project-role">角色</Label>
                <Input
                  id="project-role"
                  value={form.role}
                  onChange={(e) => update("role", e.target.value)}
                  placeholder="如：后端负责人"
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="project-tech">技术栈</Label>
                <Input
                  id="project-tech"
                  value={form.techStack}
                  onChange={(e) => update("techStack", e.target.value)}
                  placeholder="如：Spring Cloud, Redis, Kafka"
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label htmlFor="project-start">开始时间 *</Label>
                <Input
                  id="project-start"
                  type="month"
                  value={form.startDate}
                  onChange={(e) => update("startDate", e.target.value)}
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="project-end">结束时间</Label>
                <Input
                  id="project-end"
                  type="month"
                  value={form.endDate}
                  disabled={form.ongoing}
                  onChange={(e) => update("endDate", e.target.value)}
                />
                <label className="flex cursor-pointer items-center gap-2 text-dp-sm">
                  <Checkbox
                    checked={form.ongoing}
                    onCheckedChange={(checked) => update("ongoing", checked === true)}
                  />
                  至今（进行中）
                </label>
              </div>
            </div>

            <div className="space-y-2">
              <Label htmlFor="project-highlights">主要成果</Label>
              <Textarea
                id="project-highlights"
                value={form.highlights}
                onChange={(e) => update("highlights", e.target.value)}
                placeholder={"每行一条，如：\n主导订单链路拆分，QPS 提升 3 倍"}
                rows={3}
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="project-desc">项目描述</Label>
              <Textarea
                id="project-desc"
                value={form.description}
                onChange={(e) => update("description", e.target.value)}
                placeholder="项目背景与个人职责"
                rows={3}
              />
            </div>
          </div>

          <DialogFooter>
            <DialogFooterActions
              onCancel={() => setDialogOpen(false)}
              onSave={handleSave}
              saving={saving}
              canSubmit={validateProjectForm(form) === null}
              saveLabel={editing ? "保存修改" : "创建项目"}
            />
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <ConfirmDialog />
    </div>
  );
}
