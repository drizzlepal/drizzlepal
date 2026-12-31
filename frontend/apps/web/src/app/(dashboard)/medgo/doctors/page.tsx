"use client";

import * as React from "react";
import { Plus, RefreshCw } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Badge } from "@workspace/ui/components/badge";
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
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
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
  createMedgoDoctor,
  deleteMedgoDoctor,
  fetchMedgoDepartments,
  fetchMedgoDoctors,
  setMedgoDoctorAccepting,
  updateMedgoDoctor,
} from "@/lib/client/apis/medgo-api";
import {
  MEDGO_DOCTOR_TITLE_OPTIONS,
  type MedgoDepartment,
  type MedgoDoctor,
  type MedgoDoctorTitle,
} from "@/lib/models/medgo.model";

interface DoctorFormState {
  id: string | null;
  deptId: string;
  name: string;
  title: MedgoDoctorTitle;
  skills: string;
  intro: string;
  accepting: boolean;
}

const EMPTY_FORM: DoctorFormState = {
  id: null,
  deptId: "",
  name: "",
  title: "ATTENDING",
  skills: "",
  intro: "",
  accepting: true,
};

export default function MedgoDoctorsPage() {
  const [departments, setDepartments] = React.useState<MedgoDepartment[]>([]);
  const [deptFilter, setDeptFilter] = React.useState<string>("all");
  const [keyword, setKeyword] = React.useState("");
  const [doctors, setDoctors] = React.useState<MedgoDoctor[]>([]);
  const [loading, setLoading] = React.useState(false);
  const [formOpen, setFormOpen] = React.useState(false);
  const [form, setForm] = React.useState<DoctorFormState>(EMPTY_FORM);
  const [submitting, setSubmitting] = React.useState(false);

  const load = React.useCallback(async () => {
    setLoading(true);
    try {
      const result = await fetchMedgoDoctors({
        deptId: deptFilter === "all" ? undefined : deptFilter,
        keyword: keyword.trim() || undefined,
        page: 1,
        size: 200,
      });
      setDoctors(result.records);
    } catch (error) {
      toast.error(getErrorMessage(error, "加载医生失败"));
    } finally {
      setLoading(false);
    }
  }, [deptFilter, keyword]);

  React.useEffect(() => {
    void fetchMedgoDepartments(1, 200)
      .then((result) => setDepartments(result.records))
      .catch(() => setDepartments([]));
  }, []);

  React.useEffect(() => {
    void load();
  }, [load]);

  const openCreate = () => {
    setForm({ ...EMPTY_FORM, deptId: departments[0]?.id ?? "" });
    setFormOpen(true);
  };

  const openEdit = (doctor: MedgoDoctor) => {
    setForm({
      id: doctor.id,
      deptId: doctor.deptId,
      name: doctor.name,
      title: doctor.title,
      skills: (doctor.skills ?? []).join("、"),
      intro: doctor.intro ?? "",
      accepting: doctor.accepting,
    });
    setFormOpen(true);
  };

  const submit = async () => {
    if (!form.deptId) {
      toast.error("请选择科室");
      return;
    }
    if (!form.name.trim()) {
      toast.error("医生姓名不能为空");
      return;
    }
    setSubmitting(true);
    try {
      const payload = {
        deptId: form.deptId,
        name: form.name.trim(),
        title: form.title,
        skills: form.skills
          .split(/[、,，]/)
          .map((skill) => skill.trim())
          .filter(Boolean),
        intro: form.intro.trim() || null,
        accepting: form.accepting,
      };
      if (form.id) {
        await updateMedgoDoctor(form.id, payload);
        toast.success("医生已更新");
      } else {
        await createMedgoDoctor(payload);
        toast.success("医生已创建");
      }
      setFormOpen(false);
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error, "保存医生失败"));
    } finally {
      setSubmitting(false);
    }
  };

  const toggleAccepting = async (doctor: MedgoDoctor) => {
    try {
      await setMedgoDoctorAccepting(doctor.id, !doctor.accepting);
      toast.success(doctor.accepting ? "已停诊" : "已恢复接诊");
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error, "操作失败"));
    }
  };

  const remove = async (doctor: MedgoDoctor) => {
    if (!window.confirm(`确认删除医生「${doctor.name}」？`)) return;
    try {
      await deleteMedgoDoctor(doctor.id);
      toast.success("医生已删除");
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error, "删除医生失败"));
    }
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-lg font-semibold">医生管理</h1>
        <div className="flex items-center gap-2">
          <Select value={deptFilter} onValueChange={setDeptFilter}>
            <SelectTrigger className="w-40">
              <SelectValue placeholder="全部科室" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="all">全部科室</SelectItem>
              {departments.map((department) => (
                <SelectItem key={department.id} value={department.id}>
                  {department.name}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          <Input
            className="w-48"
            value={keyword}
            onChange={(event) => setKeyword(event.target.value)}
            placeholder="医生姓名关键字"
          />
          <Button variant="outline" size="sm" onClick={() => void load()} disabled={loading}>
            <RefreshCw className="size-4" />
            刷新
          </Button>
          <Button size="sm" onClick={openCreate}>
            <Plus className="size-4" />
            新建医生
          </Button>
        </div>
      </div>
      {doctors.length === 0 && !loading ? (
        <EmptyState title="暂无医生" description="点击右上角新建医生" />
      ) : (
        <div className="rounded-lg border">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>姓名</TableHead>
                <TableHead>科室</TableHead>
                <TableHead>职称</TableHead>
                <TableHead>擅长</TableHead>
                <TableHead className="w-24">接诊</TableHead>
                <TableHead className="w-40">操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {doctors.map((doctor) => (
                <TableRow key={doctor.id}>
                  <TableCell className="font-medium">{doctor.name}</TableCell>
                  <TableCell>{doctor.deptName ?? "-"}</TableCell>
                  <TableCell>{doctor.titleLabel ?? doctor.title}</TableCell>
                  <TableCell className="max-w-72 truncate">
                    {(doctor.skills ?? []).join("、") || "-"}
                  </TableCell>
                  <TableCell>
                    <Badge variant={doctor.accepting ? "default" : "secondary"}>
                      {doctor.accepting ? "接诊中" : "已停诊"}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <div className="flex gap-2">
                      <Button variant="outline" size="sm" onClick={() => openEdit(doctor)}>
                        编辑
                      </Button>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => void toggleAccepting(doctor)}
                      >
                        {doctor.accepting ? "停诊" : "接诊"}
                      </Button>
                      <Button
                        variant="destructive"
                        size="sm"
                        onClick={() => void remove(doctor)}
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
            <DialogTitle>{form.id ? "编辑医生" : "新建医生"}</DialogTitle>
          </DialogHeader>
          <div className="flex flex-col gap-4">
            <div className="flex flex-col gap-2">
              <Label>科室</Label>
              <Select
                value={form.deptId}
                onValueChange={(value) => setForm({ ...form, deptId: value })}
              >
                <SelectTrigger>
                  <SelectValue placeholder="选择科室" />
                </SelectTrigger>
                <SelectContent>
                  {departments.map((department) => (
                    <SelectItem key={department.id} value={department.id}>
                      {department.name}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="flex flex-col gap-2">
              <Label htmlFor="medgo-doctor-name">姓名</Label>
              <Input
                id="medgo-doctor-name"
                value={form.name}
                onChange={(event) => setForm({ ...form, name: event.target.value })}
              />
            </div>
            <div className="flex flex-col gap-2">
              <Label>职称</Label>
              <Select
                value={form.title}
                onValueChange={(value) => setForm({ ...form, title: value as MedgoDoctorTitle })}
              >
                <SelectTrigger>
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {MEDGO_DOCTOR_TITLE_OPTIONS.map((option) => (
                    <SelectItem key={option.value} value={option.value}>
                      {option.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="flex flex-col gap-2">
              <Label htmlFor="medgo-doctor-skills">擅长（顿号分隔）</Label>
              <Input
                id="medgo-doctor-skills"
                value={form.skills}
                onChange={(event) => setForm({ ...form, skills: event.target.value })}
                placeholder="如：高血压、冠心病"
              />
            </div>
            <div className="flex flex-col gap-2">
              <Label htmlFor="medgo-doctor-intro">简介</Label>
              <Input
                id="medgo-doctor-intro"
                value={form.intro}
                onChange={(event) => setForm({ ...form, intro: event.target.value })}
              />
            </div>
            <label className="flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                checked={form.accepting}
                onChange={(event) => setForm({ ...form, accepting: event.target.checked })}
              />
              接受接诊
            </label>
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
