"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { useConfirm } from "@workspace/ui/components/confirm";
import {
  cancelTask,
  createTaskDefinition,
  deleteTaskDefinition,
  fetchTaskLogs,
  triggerTask,
  updateTaskDefinition,
} from "@/lib/taskcenter-api";
import type {
  SchedulerProviderType,
  TaskDefinition,
  TaskExecution,
  TaskLog,
  TaskType,
} from "@workspace/domains-taskcenter/domain";
import { TaskCenterWorkspace } from "@workspace/business-ui/components/task-center";
import type { TaskCenterFormState } from "@workspace/business-ui/components/task-center";

type Tab = "definitions" | "executions";

interface Props {
  definitions: TaskDefinition[];
  definitionsTotal: number;
  executions: TaskExecution[];
  executionsTotal: number;
  page: number;
  size: number;
  keyword: string;
  status: string;
  activeTab: Tab;
}

const EMPTY_FORM = {
  code: "",
  name: "",
  description: "",
  taskType: "MANUAL" as TaskType,
  cronExpression: "",
  handlerName: "defaultTaskHandler",
  parameterJson: "{}",
  timeoutSeconds: "3600",
  maxRetries: "0",
  retryIntervalSeconds: "0",
  enabled: true,
  providerType: "LOCAL" as SchedulerProviderType,
};

export function TaskCenterClient(props: Props) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();
  const [keywordInput, setKeywordInput] = React.useState(props.keyword);
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<TaskDefinition | null>(null);
  const [form, setForm] = React.useState<TaskCenterFormState>(EMPTY_FORM);
  const [saving, setSaving] = React.useState(false);
  const [logsOpen, setLogsOpen] = React.useState(false);
  const [logs, setLogs] = React.useState<TaskLog[]>([]);
  const [logsExecution, setLogsExecution] = React.useState<TaskExecution | null>(null);
  const { confirm, ConfirmDialog } = useConfirm();

  React.useEffect(() => setKeywordInput(props.keyword), [props.keyword]);

  const updateParams = React.useCallback((patch: Record<string, string | number | null>) => {
    const params = new URLSearchParams();
    const values = {
      tab: props.activeTab === "definitions" ? null : props.activeTab,
      page: props.page === 1 ? null : props.page,
      size: props.size === 20 ? null : props.size,
      keyword: props.keyword || null,
      status: props.status || null,
      ...patch,
    };
    Object.entries(values).forEach(([key, value]) => {
      if (value !== null && value !== "" && value !== undefined) params.set(key, String(value));
    });
    startTransition(() => router.replace(`${pathname}${params.toString() ? `?${params}` : ""}`, { scroll: false }));
  }, [pathname, props.activeTab, props.keyword, props.page, props.size, props.status, router]);

  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      if (props.activeTab === "definitions" && keywordInput !== props.keyword) {
        updateParams({ keyword: keywordInput || null, page: 1 });
      }
    }, 350);
    return () => window.clearTimeout(timer);
  }, [keywordInput, props.activeTab, props.keyword, updateParams]);

  const refresh = React.useCallback(() => startTransition(() => router.refresh()), [router]);
  const openCreate = React.useCallback(() => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setDialogOpen(true);
  }, []);
  const openEdit = React.useCallback((definition: TaskDefinition) => {
    setEditing(definition);
    setForm({
      code: definition.code,
      name: definition.name,
      description: definition.description ?? "",
      taskType: definition.taskType,
      cronExpression: definition.cronExpression ?? "",
      handlerName: definition.handlerName,
      parameterJson: definition.parameterJson ?? "{}",
      timeoutSeconds: String(definition.timeoutSeconds ?? 3600),
      maxRetries: String(definition.maxRetries ?? 0),
      retryIntervalSeconds: String(definition.retryIntervalSeconds ?? 0),
      enabled: definition.enabled,
      providerType: definition.providerType,
    });
    setDialogOpen(true);
  }, []);

  const runDefinition = React.useCallback(async (definition: TaskDefinition) => {
    try {
      await triggerTask({ taskDefinitionCode: definition.code, requestJson: definition.parameterJson, triggerSource: "MANUAL" });
      toast.success("任务已触发");
      refresh();
    } catch (error) {
      toast.error("触发失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  }, [refresh]);

  const removeDefinition = React.useCallback(async (definition: TaskDefinition) => {
    if (!(await confirm({ title: "删除任务模板", description: `确定删除「${definition.name}」吗？`, confirmVariant: "destructive", confirmText: "删除" }))) return;
    try {
      await deleteTaskDefinition(definition.id);
      toast.success("任务模板已删除");
      refresh();
    } catch (error) {
      toast.error("删除失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  }, [confirm, refresh]);

  const saveDefinition = React.useCallback(async () => {
    const payload = {
      code: form.code.trim(),
      name: form.name.trim(),
      description: form.description || null,
      taskType: form.taskType,
      cronExpression: form.cronExpression || null,
      handlerName: form.handlerName.trim(),
      parameterJson: form.parameterJson || null,
      timeoutSeconds: Number(form.timeoutSeconds) || 3600,
      maxRetries: Number(form.maxRetries) || 0,
      retryIntervalSeconds: Number(form.retryIntervalSeconds) || 0,
      enabled: form.enabled,
      providerType: form.providerType,
    };
    setSaving(true);
    try {
      if (editing) await updateTaskDefinition(editing.id, payload);
      else await createTaskDefinition(payload);
      toast.success(editing ? "任务模板已更新" : "任务模板已创建");
      setDialogOpen(false);
      refresh();
    } catch (error) {
      toast.error("保存失败", { description: getErrorMessage(error, "请稍后重试") });
    } finally {
      setSaving(false);
    }
  }, [editing, form, refresh]);

  const showLogs = React.useCallback(async (execution: TaskExecution) => {
    try {
      setLogsExecution(execution);
      setLogs(await fetchTaskLogs(execution.id));
      setLogsOpen(true);
    } catch (error) {
      toast.error("日志加载失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  }, []);

  const stopExecution = React.useCallback(async (execution: TaskExecution) => {
    try {
      await cancelTask(execution.id);
      toast.success("执行已取消");
      refresh();
    } catch (error) {
      toast.error("取消失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  }, [refresh]);

  return (
    <>
      <TaskCenterWorkspace
      {...props}
      keywordInput={keywordInput}
      isPending={isPending}
      dialogOpen={dialogOpen}
      editing={editing}
      form={form}
      saving={saving}
      logsOpen={logsOpen}
      logs={logs}
      logsExecution={logsExecution}
      onKeywordChange={setKeywordInput}
      onTabChange={(tab: Tab) => updateParams({ tab, page: 1, status: null })}
      onPageChange={(page: number) => updateParams({ page })}
      onPageSizeChange={(size: number) => updateParams({ size, page: 1 })}
      onStatusChange={(status: string) => updateParams({ status: status === "ALL" ? null : status, page: 1 })}
      onRefresh={refresh}
      onCreate={openCreate}
      onEdit={openEdit}
      onDelete={removeDefinition}
      onRun={runDefinition}
      onSave={saveDefinition}
      onFormChange={setForm}
      onDialogChange={setDialogOpen}
      onLogs={showLogs}
      onCancel={stopExecution}
      onLogsChange={setLogsOpen}
      />
      <ConfirmDialog />
    </>
  );
}
