"use client";

import type { Dispatch, SetStateAction } from "react";
import { Activity, Clock3, Code2, Database, Plus, RefreshCw, Search, Settings2 } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Pagination } from "@workspace/ui/components/pagination";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import type { TaskDefinition, TaskExecution, TaskLog, TaskExecutionStatus } from "@workspace/domains-taskcenter/domain";
import { TaskCenterMetric } from "./metric";
import { TaskDefinitionTable, TaskExecutionTable } from "./tables";
import { TaskDefinitionDialog, type TaskCenterFormState } from "./forms";
import { TaskExecutionLogsDialog } from "./logs";
import { TaskCenterStatusLabel } from "./status";

export interface TaskCenterWorkspaceProps {
  definitions: TaskDefinition[];
  definitionsTotal: number;
  executions: TaskExecution[];
  executionsTotal: number;
  page: number;
  size: number;
  keywordInput: string;
  status: string;
  activeTab: "definitions" | "executions";
  isPending: boolean;
  dialogOpen: boolean;
  editing: TaskDefinition | null;
  form: TaskCenterFormState;
  saving: boolean;
  logsOpen: boolean;
  logs: TaskLog[];
  logsExecution: TaskExecution | null;
  onKeywordChange: (value: string) => void;
  onTabChange: (value: "definitions" | "executions") => void;
  onPageChange: (value: number) => void;
  onPageSizeChange: (value: number) => void;
  onStatusChange: (value: string) => void;
  onRefresh: () => void;
  onCreate: () => void;
  onEdit: (value: TaskDefinition) => void;
  onDelete: (value: TaskDefinition) => void;
  onRun: (value: TaskDefinition) => void;
  onSave: () => void;
  onFormChange: Dispatch<SetStateAction<TaskCenterFormState>>;
  onDialogChange: (value: boolean) => void;
  onLogs: (value: TaskExecution) => void;
  onCancel: (value: TaskExecution) => void;
  onLogsChange: (value: boolean) => void;
}

export function TaskCenterWorkspace(props: TaskCenterWorkspaceProps) {
  const statuses: TaskExecutionStatus[] = ["PENDING", "RUNNING", "SUCCESS", "FAILED", "CANCELED", "TIMEOUT"];
  return (
    <div className="flex min-h-full flex-col gap-5 p-5 lg:p-7">
      <header className="flex flex-col justify-between gap-4 border-b border-border/70 pb-5 md:flex-row md:items-end">
        <div><div className="ui-eyebrow mb-2 flex items-center gap-2 text-primary"><Activity className="size-4" />任务中心</div><h1 className="ui-page-title">任务运行台</h1><p className="mt-1 text-dp-md text-muted-foreground">统一管理任务定义、调度引擎和每次执行记录。</p></div>
        <div className="flex items-center gap-2"><Button variant="outline" size="icon" onClick={props.onRefresh} disabled={props.isPending} aria-label="刷新"><RefreshCw className={props.isPending ? "size-4 animate-spin" : "size-4"} /></Button>{props.activeTab === "definitions" && <Button onClick={props.onCreate}><Plus className="size-4" />新建任务</Button>}</div>
      </header>
      <div className="grid gap-3 sm:grid-cols-3"><TaskCenterMetric icon={Code2} label="任务模板" value={props.definitionsTotal} detail="可编排任务定义" /><TaskCenterMetric icon={Activity} label="执行记录" value={props.executionsTotal} detail="最近一次查询范围" /><TaskCenterMetric icon={Settings2} label="调度引擎" value="3" detail="Local / XXL / Dolphin" /></div>
      <Tabs value={props.activeTab} onValueChange={(value) => props.onTabChange(value as TaskCenterWorkspaceProps["activeTab"])} className="min-h-0 flex-1 border-0 bg-transparent p-0 shadow-none">
        <TabsList variant="line" className="mb-4 border-b border-border/70"><TabsTrigger value="definitions"><Database className="size-4" />任务模板</TabsTrigger><TabsTrigger value="executions"><Clock3 className="size-4" />执行记录</TabsTrigger></TabsList>
        <TabsContent value="definitions" className="flex min-h-0 flex-col gap-4"><div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between"><div className="relative w-full sm:max-w-sm"><Search className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" /><Input className="pl-9" value={props.keywordInput} onChange={(event) => props.onKeywordChange(event.target.value)} placeholder="搜索编码或任务名称" /></div><span className="text-dp-xs text-muted-foreground">共 {props.definitionsTotal} 个任务</span></div><TaskDefinitionTable records={props.definitions} onEdit={props.onEdit} onDelete={props.onDelete} onRun={props.onRun} /><Pagination total={props.definitionsTotal} page={props.page} pageSize={props.size} onPageChange={props.onPageChange} onPageSizeChange={props.onPageSizeChange} /></TabsContent>
        <TabsContent value="executions" className="flex min-h-0 flex-col gap-4"><div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between"><Select value={props.status || "ALL"} onValueChange={props.onStatusChange}><SelectTrigger className="w-full sm:w-45"><SelectValue placeholder="全部状态" /></SelectTrigger><SelectContent><SelectItem value="ALL">全部状态</SelectItem>{statuses.map((value) => <SelectItem key={value} value={value}><TaskCenterStatusLabel status={value} /></SelectItem>)}</SelectContent></Select><span className="text-dp-xs text-muted-foreground">共 {props.executionsTotal} 条记录</span></div><TaskExecutionTable records={props.executions} onLogs={props.onLogs} onCancel={props.onCancel} /><Pagination total={props.executionsTotal} page={props.page} pageSize={props.size} onPageChange={props.onPageChange} onPageSizeChange={props.onPageSizeChange} /></TabsContent>
      </Tabs>
      <TaskDefinitionDialog open={props.dialogOpen} onOpenChange={props.onDialogChange} editing={Boolean(props.editing)} form={props.form} setForm={props.onFormChange} saving={props.saving} onSave={props.onSave} /><TaskExecutionLogsDialog open={props.logsOpen} onOpenChange={props.onLogsChange} execution={props.logsExecution} logs={props.logs} />
    </div>
  );
}
