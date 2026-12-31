"use client";

import * as React from "react";
import { CalendarPlus, RefreshCw } from "lucide-react";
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
  closeMedgoShift,
  fetchMedgoDepartments,
  fetchMedgoDoctors,
  fetchMedgoShifts,
  generateMedgoShifts,
  openMedgoShift,
} from "@/lib/client/apis/medgo-api";
import {
  MEDGO_PERIOD_OPTIONS,
  medgoPeriodLabel,
  type MedgoDepartment,
  type MedgoDoctor,
  type MedgoSlotPeriod,
  type MedgoShift,
} from "@/lib/models/medgo.model";

interface GenerateFormState {
  doctorId: string;
  startDate: string;
  days: string;
  periods: MedgoSlotPeriod[];
  timeRange: string;
  fee: string;
  totalQuota: string;
}

const today = () => new Date().toISOString().slice(0, 10);

const EMPTY_GENERATE: GenerateFormState = {
  doctorId: "",
  startDate: today(),
  days: "7",
  periods: ["MORNING", "AFTERNOON"],
  timeRange: "08:00-12:00",
  fee: "50",
  totalQuota: "20",
};

export default function MedgoShiftsPage() {
  const [departments, setDepartments] = React.useState<MedgoDepartment[]>([]);
  const [deptFilter, setDeptFilter] = React.useState<string>("all");
  const [shifts, setShifts] = React.useState<MedgoShift[]>([]);
  const [loading, setLoading] = React.useState(false);
  const [generateOpen, setGenerateOpen] = React.useState(false);
  const [generateForm, setGenerateForm] = React.useState<GenerateFormState>(EMPTY_GENERATE);
  const [submitting, setSubmitting] = React.useState(false);

  const load = React.useCallback(async () => {
    setLoading(true);
    try {
      const result = await fetchMedgoShifts({
        deptId: deptFilter === "all" ? undefined : deptFilter,
        dateFrom: today(),
        page: 1,
        size: 200,
      });
      setShifts(result.records);
    } catch (error) {
      toast.error(getErrorMessage(error, "加载排班失败"));
    } finally {
      setLoading(false);
    }
  }, [deptFilter]);

  React.useEffect(() => {
    void fetchMedgoDepartments(1, 200)
      .then((result) => setDepartments(result.records))
      .catch(() => setDepartments([]));
  }, []);

  React.useEffect(() => {
    void load();
  }, [load]);

  const togglePeriod = (period: MedgoSlotPeriod) => {
    setGenerateForm((prev) => ({
      ...prev,
      periods: prev.periods.includes(period)
        ? prev.periods.filter((value) => value !== period)
        : [...prev.periods, period],
    }));
  };

  const submitGenerate = async () => {
    if (!generateForm.doctorId) {
      toast.error("请选择医生");
      return;
    }
    if (generateForm.periods.length === 0) {
      toast.error("至少选择一个午别");
      return;
    }
    setSubmitting(true);
    try {
      const result = await generateMedgoShifts({
        doctorId: generateForm.doctorId,
        startDate: generateForm.startDate,
        days: Number(generateForm.days) || 7,
        periods: generateForm.periods,
        timeRange: generateForm.timeRange.trim() || "08:00-12:00",
        fee: Number(generateForm.fee) || 0,
        totalQuota: Number(generateForm.totalQuota) || 20,
      });
      toast.success(`已生成 ${result.created} 条排班`);
      setGenerateOpen(false);
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error, "生成排班失败"));
    } finally {
      setSubmitting(false);
    }
  };

  const doctorsCache = React.useRef<MedgoDoctor[]>([]);
  React.useEffect(() => {
    void fetchMedgoDoctors({ page: 1, size: 200 })
      .then((result) => {
        doctorsCache.current = result.records;
      })
      .catch(() => {
        doctorsCache.current = [];
      });
  }, []);

  const doctorName = (doctorId: string) =>
    doctorsCache.current.find((doctor) => doctor.id === doctorId)?.name ?? doctorId;

  const toggleStatus = async (shift: MedgoShift) => {
    try {
      if (shift.status === "OPEN") {
        await closeMedgoShift(shift.id);
        toast.success("已停诊");
      } else {
        await openMedgoShift(shift.id);
        toast.success("已恢复开放");
      }
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error, "操作失败"));
    }
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-lg font-semibold">号源排班</h1>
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
          <Button variant="outline" size="sm" onClick={() => void load()} disabled={loading}>
            <RefreshCw className="size-4" />
            刷新
          </Button>
          <Button size="sm" onClick={() => setGenerateOpen(true)}>
            <CalendarPlus className="size-4" />
            生成排班
          </Button>
        </div>
      </div>
      {shifts.length === 0 && !loading ? (
        <EmptyState title="暂无排班" description="点击右上角按医生批量生成排班" />
      ) : (
        <div className="rounded-lg border">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>日期</TableHead>
                <TableHead>午别</TableHead>
                <TableHead>医生</TableHead>
                <TableHead>时段</TableHead>
                <TableHead>费用</TableHead>
                <TableHead>号源</TableHead>
                <TableHead className="w-24">状态</TableHead>
                <TableHead className="w-24">操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {shifts.map((shift) => (
                <TableRow key={shift.id}>
                  <TableCell>{shift.date}</TableCell>
                  <TableCell>{medgoPeriodLabel(shift.period)}</TableCell>
                  <TableCell>{shift.doctorName ?? doctorName(shift.doctorId)}</TableCell>
                  <TableCell>{shift.timeRange ?? "-"}</TableCell>
                  <TableCell>¥{shift.fee}</TableCell>
                  <TableCell>
                    {shift.bookedQuota}/{shift.totalQuota}
                  </TableCell>
                  <TableCell>
                    <Badge variant={shift.status === "OPEN" ? "default" : "secondary"}>
                      {shift.status === "OPEN" ? "开放" : "停诊"}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <Button variant="outline" size="sm" onClick={() => void toggleStatus(shift)}>
                      {shift.status === "OPEN" ? "停诊" : "开放"}
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      )}

      <Dialog open={generateOpen} onOpenChange={setGenerateOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>批量生成排班</DialogTitle>
          </DialogHeader>
          <div className="flex flex-col gap-4">
            <div className="flex flex-col gap-2">
              <Label>医生</Label>
              <Select
                value={generateForm.doctorId}
                onValueChange={(value) => setGenerateForm({ ...generateForm, doctorId: value })}
              >
                <SelectTrigger>
                  <SelectValue placeholder="选择医生" />
                </SelectTrigger>
                <SelectContent>
                  {doctorsCache.current.map((doctor) => (
                    <SelectItem key={doctor.id} value={doctor.id}>
                      {doctor.name}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="grid grid-cols-2 gap-4">
              <div className="flex flex-col gap-2">
                <Label htmlFor="medgo-shift-start">开始日期</Label>
                <Input
                  id="medgo-shift-start"
                  type="date"
                  value={generateForm.startDate}
                  onChange={(event) =>
                    setGenerateForm({ ...generateForm, startDate: event.target.value })
                  }
                />
              </div>
              <div className="flex flex-col gap-2">
                <Label htmlFor="medgo-shift-days">连续天数</Label>
                <Input
                  id="medgo-shift-days"
                  type="number"
                  min="1"
                  value={generateForm.days}
                  onChange={(event) =>
                    setGenerateForm({ ...generateForm, days: event.target.value })
                  }
                />
              </div>
            </div>
            <div className="flex flex-col gap-2">
              <Label>午别（多选）</Label>
              <div className="flex gap-3">
                {MEDGO_PERIOD_OPTIONS.map((option) => (
                  <label key={option.value} className="flex items-center gap-1.5 text-sm">
                    <input
                      type="checkbox"
                      checked={generateForm.periods.includes(option.value)}
                      onChange={() => togglePeriod(option.value)}
                    />
                    {option.label}
                  </label>
                ))}
              </div>
            </div>
            <div className="grid grid-cols-3 gap-4">
              <div className="flex flex-col gap-2">
                <Label htmlFor="medgo-shift-range">时段</Label>
                <Input
                  id="medgo-shift-range"
                  value={generateForm.timeRange}
                  onChange={(event) =>
                    setGenerateForm({ ...generateForm, timeRange: event.target.value })
                  }
                />
              </div>
              <div className="flex flex-col gap-2">
                <Label htmlFor="medgo-shift-fee">费用</Label>
                <Input
                  id="medgo-shift-fee"
                  type="number"
                  value={generateForm.fee}
                  onChange={(event) => setGenerateForm({ ...generateForm, fee: event.target.value })}
                />
              </div>
              <div className="flex flex-col gap-2">
                <Label htmlFor="medgo-shift-quota">每半天号量</Label>
                <Input
                  id="medgo-shift-quota"
                  type="number"
                  value={generateForm.totalQuota}
                  onChange={(event) =>
                    setGenerateForm({ ...generateForm, totalQuota: event.target.value })
                  }
                />
              </div>
            </div>
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setGenerateOpen(false)}>
              取消
            </Button>
            <Button onClick={() => void submitGenerate()} disabled={submitting}>
              生成
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
