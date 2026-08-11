"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { usePathname, useRouter } from "next/navigation";
import { getErrorMessage } from "@/lib/errors";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@/components/auth/admin-toolbar";
import {
  createSchedule,
  deleteAdminSchedule,
  updateSchedule,
} from "@/lib/schedule-api";
import type { Schedule } from "@/lib/models";
import { SchedulesTable } from "./schedules-table";
import { ScheduleFormDialog } from "./schedule-form-dialog";
import { ScheduleDetailDialog } from "./schedule-detail-dialog";
import { ScheduleFilters } from "./schedule-filters";
import { ScheduleSidebar } from "./schedule-sidebar";
import {
  EMPTY_FORM,
  toFormState,
  toPayload,
  type ScheduleFormState,
} from "./schedule-form";
import type { DateTimeRange } from "@workspace/ui/components/date-time-range-picker";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";

interface SchedulesClientProps {
  initialRecords: Schedule[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
  initialFrom: string | null;
  initialTo: string | null;
  tagTree: TreeNodeData[];
}

function parseDate(iso: string | null): Date | undefined {
  if (!iso) return undefined;
  const date = new Date(iso);
  return Number.isNaN(date.getTime()) ? undefined : date;
}

export function SchedulesClient({
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
  initialFrom,
  initialTo,
  tagTree,
}: SchedulesClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;

  const [keywordInput, setKeywordInput] = React.useState(initialKeyword);
  const [dateRange, setDateRange] = React.useState<DateTimeRange | undefined>(
    () => {
      const from = parseDate(initialFrom);
      const to = parseDate(initialTo);
      return from || to ? { from, to } : undefined;
    },
  );

  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<Schedule | null>(null);
  const [saving, setSaving] = React.useState(false);
  const [form, setForm] = React.useState<ScheduleFormState>(EMPTY_FORM);
  const [viewing, setViewing] = React.useState<Schedule | null>(null);

  const { confirm, ConfirmDialog } = useConfirm();

  React.useEffect(() => {
    setKeywordInput(keyword);
  }, [keyword]);

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const params = new URLSearchParams();
      const entries: Record<string, string | number | null> = {
        keyword: keyword || null,
        page: page === 1 ? null : page,
        size: size === 20 ? null : size,
        from: initialFrom,
        to: initialTo,
        ...patch,
      };
      Object.entries(entries).forEach(([key, value]) => {
        if (value === null || value === "" || value === undefined) return;
        if (key === "page" && Number(value) === 1) return;
        if (key === "size" && Number(value) === 20) return;
        params.set(key, String(value));
      });
      const query = params.toString();
      startTransition(() => {
        router.replace(query ? `${pathname}?${query}` : pathname, {
          scroll: false,
        });
      });
    },
    [initialFrom, initialTo, keyword, page, pathname, router, size],
  );

  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      if (keywordInput !== keyword) {
        updateParams({ keyword: keywordInput || null, page: 1 });
      }
    }, 400);
    return () => window.clearTimeout(timer);
  }, [keyword, keywordInput, updateParams]);

  const refresh = React.useCallback(() => {
    startTransition(() => router.refresh());
  }, [router]);

  const handleDateRangeChange = React.useCallback(
    (next: DateTimeRange | undefined) => {
      setDateRange(next);
      updateParams({
        from: next?.from ? next.from.toISOString() : null,
        to: next?.to ? next.to.toISOString() : null,
        page: 1,
      });
    },
    [updateParams],
  );

  const resetFilters = React.useCallback(() => {
    setKeywordInput("");
    setDateRange(undefined);
    updateParams({ keyword: null, from: null, to: null, page: 1 });
  }, [updateParams]);

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  }, []);

  const openEdit = React.useCallback((schedule: Schedule) => {
    setEditing(schedule);
    setForm(toFormState(schedule));
    setDialogOpen(true);
  }, []);

  const handleSave = async () => {
    const payload = toPayload(form);

    if (editing) {
      await updateSchedule(editing.id, payload);
      toast.success("日程已更新");
    } else {
      await createSchedule(payload);
      toast.success("日程已创建");
    }
    setDialogOpen(false);
    refresh();
  };

  const handleDelete = async (schedule: Schedule) => {
    const ok = await confirm({
      title: "删除日程",
      description: `确定要删除日程「${schedule.title}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteAdminSchedule(schedule.id);
    toast.success("日程已删除");
    refresh();
  };

  const canSubmit = Boolean(
    form.title.trim() &&
      form.startTime &&
      form.endTime &&
      form.endTime.getTime() >= form.startTime.getTime(),
  );

  const hasActiveFilters = Boolean(keywordInput.trim() || dateRange?.from);

  return (
    <div className="flex h-full min-h-0 gap-4 p-4">
      <ScheduleSidebar
        value={dateRange}
        onValueChange={handleDateRangeChange}
      />

      <div className="flex min-h-0 min-w-0 flex-1 flex-col gap-4">
        <AdminToolbar
          title="日程管理"
          description="统一维护平台日程：时间、优先级与状态"
          keyword={keywordInput}
          onKeywordChange={(value) => {
            setKeywordInput(value);
          }}
          onCreate={openCreate}
          createLabel="新建日程"
        />

        <ScheduleFilters
          value={dateRange}
          onValueChange={handleDateRangeChange}
          hasActiveFilters={hasActiveFilters}
          onReset={resetFilters}
        />

        <Pagination
          className="shrink-0"
          total={initialTotal}
          page={page}
          pageSize={size}
          onPageChange={(nextPage) => updateParams({ page: nextPage })}
          onPageSizeChange={(nextSize) => updateParams({ size: nextSize, page: 1 })}
        />

        <div className="min-h-0 flex-1">
          <SchedulesTable
            records={initialRecords}
            loading={isPending}
            onView={setViewing}
            onEdit={openEdit}
            onDelete={(schedule) => {
              handleDelete(schedule).catch(() => undefined);
            }}
          />
        </div>
      </div>

      <ScheduleFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        form={form}
        onFormChange={setForm}
        saving={saving}
        canSubmit={canSubmit}
        tagTree={tagTree}
        onSave={() => {
          setSaving(true);
          handleSave()
            .catch((error) => {
              toast.error("保存失败", {
                description: getErrorMessage(error, "请稍后重试"),
              });
            })
            .finally(() => setSaving(false));
        }}
      />

      <ScheduleDetailDialog schedule={viewing} onClose={() => setViewing(null)} />

      <ConfirmDialog />
    </div>
  );
}
