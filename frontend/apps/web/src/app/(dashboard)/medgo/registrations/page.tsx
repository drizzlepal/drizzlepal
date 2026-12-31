"use client";

import * as React from "react";
import { RefreshCw } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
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
  completeMedgoRegistration,
  fetchMedgoRegistrations,
  refundMedgoShiftRegistrations,
} from "@/lib/client/apis/medgo-api";
import {
  MEDGO_REGISTRATION_STATUS_OPTIONS,
  medgoPeriodLabel,
  medgoStatusLabel,
  type MedgoRegistration,
  type MedgoRegistrationStatus,
} from "@/lib/models/medgo.model";

const STATUS_VARIANT: Record<
  MedgoRegistrationStatus,
  "default" | "secondary" | "destructive" | "outline"
> = {
  PENDING: "outline",
  PAID: "default",
  CANCELLED: "secondary",
  COMPLETED: "default",
  CLOSED: "destructive",
};

export default function MedgoRegistrationsPage() {
  const [keyword, setKeyword] = React.useState("");
  const [status, setStatus] = React.useState<string>("all");
  const [registrations, setRegistrations] = React.useState<MedgoRegistration[]>([]);
  const [loading, setLoading] = React.useState(false);

  const load = React.useCallback(async () => {
    setLoading(true);
    try {
      const result = await fetchMedgoRegistrations({
        keyword: keyword.trim() || undefined,
        status: status === "all" ? undefined : (status as MedgoRegistrationStatus),
        page: 1,
        size: 200,
      });
      setRegistrations(result.records);
    } catch (error) {
      toast.error(getErrorMessage(error, "加载挂号记录失败"));
    } finally {
      setLoading(false);
    }
  }, [keyword, status]);

  React.useEffect(() => {
    void load();
  }, [load]);

  const complete = async (registration: MedgoRegistration) => {
    try {
      await completeMedgoRegistration(registration.id);
      toast.success("已完成就诊");
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error, "操作失败"));
    }
  };

  const refundShift = async (registration: MedgoRegistration) => {
    if (!window.confirm("确认对该号源下所有有效挂号执行停诊退号？")) return;
    try {
      const result = await refundMedgoShiftRegistrations(registration.shiftId);
      toast.success(`已退号 ${result.refunded} 单`);
      await load();
    } catch (error) {
      toast.error(getErrorMessage(error, "退号失败"));
    }
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-lg font-semibold">挂号记录</h1>
        <div className="flex items-center gap-2">
          <Input
            className="w-56"
            value={keyword}
            onChange={(event) => setKeyword(event.target.value)}
            placeholder="流水号/患者/医生"
          />
          <Select value={status} onValueChange={setStatus}>
            <SelectTrigger className="w-32">
              <SelectValue placeholder="全部状态" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="all">全部状态</SelectItem>
              {MEDGO_REGISTRATION_STATUS_OPTIONS.map((option) => (
                <SelectItem key={option.value} value={option.value}>
                  {option.label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          <Button variant="outline" size="sm" onClick={() => void load()} disabled={loading}>
            <RefreshCw className="size-4" />
            刷新
          </Button>
        </div>
      </div>
      {registrations.length === 0 && !loading ? (
        <EmptyState title="暂无挂号记录" description="患者在小程序端挂号后在此查看" />
      ) : (
        <div className="rounded-lg border">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>流水号</TableHead>
                <TableHead>患者</TableHead>
                <TableHead>科室/医生</TableHead>
                <TableHead>就诊时间</TableHead>
                <TableHead>费用</TableHead>
                <TableHead>状态</TableHead>
                <TableHead className="w-40">操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {registrations.map((registration) => (
                <TableRow key={registration.id}>
                  <TableCell className="font-mono text-xs">{registration.serialNo}</TableCell>
                  <TableCell>
                    <div className="flex flex-col">
                      <span>{registration.patientName}</span>
                      <span className="text-xs text-muted-foreground">
                        {registration.patientPhone ?? "-"}
                      </span>
                    </div>
                  </TableCell>
                  <TableCell>
                    <div className="flex flex-col">
                      <span>{registration.deptName ?? "-"}</span>
                      <span className="text-xs text-muted-foreground">
                        {registration.doctorName ?? "-"}
                      </span>
                    </div>
                  </TableCell>
                  <TableCell>
                    {registration.date ? `${registration.date} ${registration.period ? medgoPeriodLabel(registration.period) : ""}` : "-"}
                  </TableCell>
                  <TableCell>{registration.fee == null ? "-" : `¥${registration.fee}`}</TableCell>
                  <TableCell>
                    <Badge variant={STATUS_VARIANT[registration.status]}>
                      {medgoStatusLabel(registration.status)}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <div className="flex gap-2">
                      {registration.status === "PAID" && (
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => void complete(registration)}
                        >
                          完成就诊
                        </Button>
                      )}
                      {(registration.status === "PENDING" ||
                        registration.status === "PAID") && (
                        <Button
                          variant="destructive"
                          size="sm"
                          onClick={() => void refundShift(registration)}
                        >
                          停诊退号
                        </Button>
                      )}
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      )}
    </div>
  );
}
