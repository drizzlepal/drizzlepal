"use client";

import type { Dispatch, ReactNode, SetStateAction } from "react";
import { LoaderCircle } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Textarea } from "@workspace/ui/components/textarea";
import type { SchedulerProviderType, TaskType } from "@workspace/domains-taskcenter/domain";

export interface TaskCenterFormState {
  code: string;
  name: string;
  description: string;
  taskType: TaskType;
  cronExpression: string;
  handlerName: string;
  parameterJson: string;
  timeoutSeconds: string;
  maxRetries: string;
  retryIntervalSeconds: string;
  enabled: boolean;
  providerType: SchedulerProviderType;
}

export function TaskDefinitionDialog({ open, onOpenChange, editing, form, setForm, saving, onSave }: { open: boolean; onOpenChange: (open: boolean) => void; editing: boolean; form: TaskCenterFormState; setForm: Dispatch<SetStateAction<TaskCenterFormState>>; saving: boolean; onSave: () => void }) {
  const update = <K extends keyof TaskCenterFormState>(key: K, value: TaskCenterFormState[K]) => setForm((current) => ({ ...current, [key]: value }));
  return <Dialog open={open} onOpenChange={onOpenChange}><DialogContent className="max-h-[calc(100vh-2rem)] overflow-y-auto sm:max-w-150"><DialogHeader><DialogTitle>{editing ? "编辑任务模板" : "新建任务模板"}</DialogTitle><DialogDescription>配置任务处理器和调度引擎，执行记录会统一沉淀在任务中心。</DialogDescription></DialogHeader><div className="grid gap-4 sm:grid-cols-2"><Field label="任务编码"><Input value={form.code} disabled={editing} onChange={(event) => update("code", event.target.value)} placeholder="例如 trivy-db-sync" /></Field><Field label="任务名称"><Input value={form.name} onChange={(event) => update("name", event.target.value)} placeholder="漏洞库同步" /></Field><Field label="处理器名称"><Input value={form.handlerName} onChange={(event) => update("handlerName", event.target.value)} /></Field><Field label="任务类型"><Select value={form.taskType} onValueChange={(value) => update("taskType", value as TaskType)}><SelectTrigger><SelectValue /></SelectTrigger><SelectContent>{["MANUAL", "CRON", "FIXED_RATE", "FIXED_DELAY", "ONCE"].map((value) => <SelectItem key={value} value={value}>{value}</SelectItem>)}</SelectContent></Select></Field><Field label="调度引擎"><Select value={form.providerType} onValueChange={(value) => update("providerType", value as SchedulerProviderType)}><SelectTrigger><SelectValue /></SelectTrigger><SelectContent>{["LOCAL", "XXL", "DOLPHIN"].map((value) => <SelectItem key={value} value={value}>{value}</SelectItem>)}</SelectContent></Select></Field><Field label="Cron 表达式"><Input value={form.cronExpression} onChange={(event) => update("cronExpression", event.target.value)} placeholder="0 */5 * * * ?" /></Field><Field label="超时（秒）"><Input type="number" value={form.timeoutSeconds} onChange={(event) => update("timeoutSeconds", event.target.value)} /></Field><Field label="最大重试次数"><Input type="number" value={form.maxRetries} onChange={(event) => update("maxRetries", event.target.value)} /></Field><Field label="重试间隔（秒）"><Input type="number" value={form.retryIntervalSeconds} onChange={(event) => update("retryIntervalSeconds", event.target.value)} /></Field><label className="flex items-center gap-2 self-end text-dp-md"><input type="checkbox" checked={form.enabled} onChange={(event) => update("enabled", event.target.checked)} />启用任务</label><Field label="任务描述" className="sm:col-span-2"><Textarea value={form.description} onChange={(event) => update("description", event.target.value)} rows={2} /></Field><Field label="默认参数 JSON" className="sm:col-span-2"><Textarea value={form.parameterJson} onChange={(event) => update("parameterJson", event.target.value)} rows={3} className="font-mono text-dp-xs" /></Field></div><DialogFooter><Button variant="outline" onClick={() => onOpenChange(false)}>取消</Button><Button onClick={onSave} disabled={saving || !form.code.trim() || !form.name.trim() || !form.handlerName.trim()}>{saving && <LoaderCircle className="size-4 animate-spin" />}保存</Button></DialogFooter></DialogContent></Dialog>;
}

function Field({ label, children, className = "" }: { label: string; children: ReactNode; className?: string }) { return <label className={`grid gap-1.5 text-dp-md ${className}`}><span className="text-dp-xs font-medium text-muted-foreground">{label}</span>{children}</label>; }
