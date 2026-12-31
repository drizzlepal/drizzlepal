"use client";

import * as React from "react";
import { Plus, RefreshCw } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Button } from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { Label } from "@workspace/ui/components/label";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { EmptyState } from "@workspace/ui/components/empty-state";
import {
  createMedgoDepartment,
  deleteMedgoDepartment,
  fetchMedgoDepartments,
  updateMedgoDepartment,
} from "@/lib/client/apis/medgo-api";
import type { MedgoDepartment } from "@/lib/models/medgo.model";

interface DepartmentFormState {
  id: string | null;
  name: string;
  alias: string;
  description: string;
  sort: string;
}

const EMPTY_FORM: DepartmentFormState = {
  id: null,
  name: "",
  alias: "",
  description: "",
  sort: "0",
};

export default function MedgoDepartmentsPage() {
  const [departments, setDepartments] = React.useState<MedgoDepartment[]>([]);
  const [loading, setLoading] = React.useState(false);
  const [formOpen, setFormOpen] = React.useState(false);
  const [form, setForm] = React.useState<DepartmentFormState>(EMPTY_FORM);
  const [submitting, setSubmitting] = React.useState(false);

  const load = React.useCallback(async () => {
    setLoading(true);
    try {
      const result = await fetchMedgoDepartments(1, 200);
      setDepartments(result.records);
    } catch (error) {
      toast.error(getErrorMessage(error, "加载科室失败"));
    } finally {
      setLoading(false);
    }
  }, []);

  React.useEffect(() => {
    void load();
  }, [load]);

  const openCreate = () => {
    setForm(EMPTY_FORM);
    setFormOpen(true);
  };

  const openEdit = (department: MedgoDepartment) => {
    setForm({
      id: department.id,
      name: department.name,
      alias: department.alias ?? "",
      description: department.description ?? "",
      sort: String(department.sort ?? 0),
    });
    setFormOpen(true);
  };

  const submit = async () => {
    if (!form.name.trim()) {
      toast.error("科室名称不能为空");
      return;
    }
    setSubmitting(true);
    try {
      const payload = {
        name: form.name.trim(),
        alias: form.alias.trim() || null,
        description: form.description.trim() || null,
        sort: Number(form.sort) || 0,
      };
      if (form.id) {
        await updateMedgoDepartment(form.id, payload);
        toast.success("科室已更新");
      } else {
        await createMedgoDepartment(payload);
        toast.success("科室已创建");
      }
      setFormOpen(false);
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error, "保存科室失败"));
    } finally {
      setSubmitting(false);
    }
  };

  const remove = async (department: MedgoDepartment) => {
    if (!window.confirm(`确认删除科室「${department.name}」？`)) return;
    try {
      await deleteMedgoDepartment(department.id);
      toast.success("科室已删除");
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error, "删除科室失败"));
    }
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-lg font-semibold">科室管理</h1>
        <div className="flex items-center gap-2">
          <Button variant="outline" size="sm" onClick={() => void load()} disabled={loading}>
            <RefreshCw className="size-4" />
            刷新
          </Button>
          <Button size="sm" onClick={openCreate}>
            <Plus className="size-4" />
            新建科室
          </Button>
        </div>
      </div>
      {departments.length === 0 && !loading ? (
        <EmptyState title="暂无科室" description="点击右上角新建科室" />
      ) : (
        <div className="rounded-lg border">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>名称</TableHead>
                <TableHead>别名</TableHead>
                <TableHead>简介</TableHead>
                <TableHead className="w-20">排序</TableHead>
                <TableHead className="w-32">操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {departments.map((department) => (
                <TableRow key={department.id}>
                  <TableCell className="font-medium">{department.name}</TableCell>
                  <TableCell>{department.alias ?? "-"}</TableCell>
                  <TableCell className="max-w-96 truncate">
                    {department.description ?? "-"}
                  </TableCell>
                  <TableCell>{department.sort}</TableCell>
                  <TableCell>
                    <div className="flex gap-2">
                      <Button variant="outline" size="sm" onClick={() => openEdit(department)}>
                        编辑
                      </Button>
                      <Button
                        variant="destructive"
                        size="sm"
                        onClick={() => void remove(department)}
                      >
                        删除
                      </Button>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      )}

      <Dialog open={formOpen} onOpenChange={setFormOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{form.id ? "编辑科室" : "新建科室"}</DialogTitle>
          </DialogHeader>
          <div className="flex flex-col gap-4">
            <div className="flex flex-col gap-2">
              <Label htmlFor="medgo-dept-name">名称</Label>
              <Input
                id="medgo-dept-name"
                value={form.name}
                onChange={(event) => setForm({ ...form, name: event.target.value })}
                placeholder="如：内科"
              />
            </div>
            <div className="flex flex-col gap-2">
              <Label htmlFor="medgo-dept-alias">别名</Label>
              <Input
                id="medgo-dept-alias"
                value={form.alias}
                onChange={(event) => setForm({ ...form, alias: event.target.value })}
                placeholder="可选"
              />
            </div>
            <div className="flex flex-col gap-2">
              <Label htmlFor="medgo-dept-description">简介</Label>
              <Input
                id="medgo-dept-description"
                value={form.description}
                onChange={(event) => setForm({ ...form, description: event.target.value })}
                placeholder="可选"
              />
            </div>
            <div className="flex flex-col gap-2">
              <Label htmlFor="medgo-dept-sort">排序</Label>
              <Input
                id="medgo-dept-sort"
                type="number"
                value={form.sort}
                onChange={(event) => setForm({ ...form, sort: event.target.value })}
              />
            </div>
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setFormOpen(false)}>
              取消
            </Button>
            <Button onClick={() => void submit()} disabled={submitting}>
              保存
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
