"use client";

import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@workspace/ui/components/dialog";
import type { TaskExecution, TaskLog } from "@workspace/domains-taskcenter/domain";
import { TaskCenterLogLevel } from "./status";

export function TaskExecutionLogsDialog({ open, onOpenChange, execution, logs }: { open: boolean; onOpenChange: (open: boolean) => void; execution: TaskExecution | null; logs: TaskLog[] }) {
  return <Dialog open={open} onOpenChange={onOpenChange}><DialogContent className="max-h-[calc(100vh-2rem)] overflow-hidden sm:max-w-175"><DialogHeader><DialogTitle>执行日志</DialogTitle><DialogDescription><span className="font-mono">{execution?.taskDefinitionCode}</span> · {execution?.id}</DialogDescription></DialogHeader><div className="ui-surface-inset max-h-105 overflow-auto p-3 font-mono text-dp-xs">{logs.length === 0 ? <div className="py-10 text-center font-sans text-muted-foreground">暂无日志</div> : logs.map((log) => <div key={log.id} className="grid grid-cols-[7.5rem_3.5rem_1fr] gap-3 border-b border-border/60 py-2 last:border-0"><span className="text-muted-foreground">{formatDate(log.createdAt)}</span><TaskCenterLogLevel level={log.level} /><span className="whitespace-pre-wrap break-words">{log.message}</span></div>)}</div></DialogContent></Dialog>;
}

function formatDate(value?: string | null) { return value ? new Date(value).toLocaleString("zh-CN", { hour12: false }) : "-"; }
