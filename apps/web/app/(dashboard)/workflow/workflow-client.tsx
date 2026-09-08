"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { useConfirm } from "@workspace/ui/components/confirm";
import {
  approveWorkflowNode,
  cancelWorkflowInstance,
  deleteWorkflowDefinition,
  disableWorkflowDefinition,
  fetchWorkflowInstance,
  fetchWorkflowInstances,
  publishWorkflowDefinition,
  runWorkflowDefinition,
} from "@/lib/workflow-api";
import {
  Button,
} from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { Badge } from "@workspace/ui/components/badge";
import { Pagination } from "@workspace/ui/components/pagination";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import {
  Bot,
  Clock,
  Play,
  RefreshCw,
  Square,
  UserCheck,
  Webhook,
} from "lucide-react";
import type {
  WorkflowDefinition,
  WorkflowInstance,
  WorkflowInstanceNode,
  WorkflowInstanceStatus,
  WorkflowNodeStatus,
  WorkflowNodeType,
} from "@workspace/domains-workflow/domain";
import { WorkflowDefinitionDialog } from "./definition-dialog";

type Tab = "definitions" | "instances";

interface Props {
  definitions: WorkflowDefinition[];
  definitionsTotal: number;
  page: number;
  size: number;
  keyword: string;
  status: string;
  activeTab: Tab;
}

const STATUS_COLORS: Record<WorkflowInstanceStatus, string> = {
  RUNNING: "border-sky-500/40 bg-sky-500/10 text-sky-400",
  BLOCKED: "border-amber-500/40 bg-amber-500/10 text-amber-500",
  SUCCEEDED: "border-emerald-500/40 bg-emerald-500/10 text-emerald-400",
  FAILED: "border-destructive/40 bg-destructive/10 text-destructive",
  CANCELLED: "bg-muted text-muted-foreground",
};

const NODE_STATUS_COLORS: Record<WorkflowNodeStatus, string> = {
  PENDING: "bg-muted text-muted-foreground",
  RUNNING: "border-sky-500/40 bg-sky-500/10 text-sky-400",
  BLOCKED: "border-amber-500/40 bg-amber-500/10 text-amber-500",
  SUCCEEDED: "border-emerald-500/40 bg-emerald-500/10 text-emerald-400",
  FAILED: "border-destructive/40 bg-destructive/10 text-destructive",
  CANCELLED: "bg-muted text-muted-foreground",
};

const DEF_STATUS_COLORS: Record<string, string> = {
  DRAFT: "bg-muted text-muted-foreground",
  ENABLED: "border-emerald-500/40 bg-emerald-500/10 text-emerald-400",
  DISABLED: "bg-muted text-muted-foreground",
};

const NODE_TYPE_ICON: Record<WorkflowNodeType, React.ComponentType<{ className?: string }>> = {
  AGENT: Bot,
  MANUAL: UserCheck,
  DELAY: Clock,
  HTTP: Webhook,
};

export function WorkflowClient(props: Props) {
  const router = useRouter();
  const pathname = usePathname();
  const [, startTransition] = React.useTransition();
  const [keywordInput, setKeywordInput] = React.useState(props.keyword);
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<WorkflowDefinition | null>(null);
  const [instances, setInstances] = React.useState<WorkflowInstance[]>([]);
  const [instancesTotal, setInstancesTotal] = React.useState(0);
  const [instancesLoading, setInstancesLoading] = React.useState(false);
  const [instancesPage, setInstancesPage] = React.useState(1);
  const [detail, setDetail] = React.useState<WorkflowInstance | null>(null);
  const [detailLoading, setDetailLoading] = React.useState(false);
  const [comment, setComment] = React.useState("");
  const { confirm, ConfirmDialog } = useConfirm();

  React.useEffect(() => setKeywordInput(props.keyword), [props.keyword]);

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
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
    },
    [pathname, props.activeTab, props.keyword, props.page, props.size, props.status, router],
  );

  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      if (props.activeTab === "definitions" && keywordInput !== props.keyword) {
        updateParams({ keyword: keywordInput || null, page: 1 });
      }
    }, 350);
    return () => window.clearTimeout(timer);
  }, [keywordInput, props.activeTab, props.keyword, updateParams]);

  const refresh = React.useCallback(() => startTransition(() => router.refresh()), [router]);

  const loadInstances = React.useCallback(
    async (page = instancesPage) => {
      setInstancesLoading(true);
      try {
        const result = await fetchWorkflowInstances({ page, size: 20 });
        setInstances(result.records);
        setInstancesTotal(result.total);
      } catch (error) {
        toast.error("运行记录加载失败", { description: getErrorMessage(error, "请稍后重试") });
      } finally {
        setInstancesLoading(false);
      }
    },
    [instancesPage],
  );

  React.useEffect(() => {
    if (props.activeTab !== "instances") return;
    loadInstances();
    const timer = window.setInterval(() => loadInstances(), 4000);
    return () => window.clearInterval(timer);
  }, [props.activeTab, loadInstances]);

  const openCreate = React.useCallback(() => {
    setEditing(null);
    setDialogOpen(true);
  }, []);
  const openEdit = React.useCallback((definition: WorkflowDefinition) => {
    setEditing(definition);
    setDialogOpen(true);
  }, []);

  const runDefinitionAction = React.useCallback(
    async (definition: WorkflowDefinition) => {
      try {
        const result = await runWorkflowDefinition(definition.id);
        toast.success(`流程已触发，运行号 ${result.instanceId?.slice(0, 8)}`);
        router.replace(`${pathname}?tab=instances`);
      } catch (error) {
        toast.error("触发失败", { description: getErrorMessage(error, "请稍后重试") });
      }
    },
    [pathname, router],
  );

  const publishAction = React.useCallback(
    async (definition: WorkflowDefinition) => {
      try {
        await publishWorkflowDefinition(definition.id);
        toast.success("流程已发布");
        refresh();
      } catch (error) {
        toast.error("发布失败", { description: getErrorMessage(error, "请稍后重试") });
      }
    },
    [refresh],
  );

  const disableAction = React.useCallback(
    async (definition: WorkflowDefinition) => {
      try {
        await disableWorkflowDefinition(definition.id);
        toast.success("流程已停用");
        refresh();
      } catch (error) {
        toast.error("停用失败", { description: getErrorMessage(error, "请稍后重试") });
      }
    },
    [refresh],
  );

  const removeDefinition = React.useCallback(
    async (definition: WorkflowDefinition) => {
      if (!(await confirm({ title: "删除流程定义", description: `确定删除「${definition.name}」吗？`, confirmVariant: "destructive", confirmText: "删除" }))) return;
      try {
        await deleteWorkflowDefinition(definition.id);
        toast.success("流程定义已删除");
        refresh();
      } catch (error) {
        toast.error("删除失败", { description: getErrorMessage(error, "请稍后重试") });
      }
    },
    [confirm, refresh],
  );

  const openDetail = React.useCallback(async (instance: WorkflowInstance) => {
    setDetailLoading(true);
    setDetail(instance);
    try {
      setDetail(await fetchWorkflowInstance(instance.id));
    } catch (error) {
      toast.error("详情加载失败", { description: getErrorMessage(error, "请稍后重试") });
    } finally {
      setDetailLoading(false);
    }
  }, []);

  const refreshDetailAndList = React.useCallback(
    async (detailId: string) => {
      if (detail) setDetail(await fetchWorkflowInstance(detailId));
      loadInstances(instancesPage);
    },
    [detail, instancesPage, loadInstances],
  );

  const cancelInstance = React.useCallback(
    async (instance: WorkflowInstance) => {
      if (!(await confirm({ title: "取消运行", description: `确定取消「${instance.name}」的运行吗？`, confirmVariant: "destructive", confirmText: "取消" }))) return;
      try {
        await cancelWorkflowInstance(instance.id);
        toast.success("运行已取消");
        await refreshDetailAndList(instance.id);
      } catch (error) {
        toast.error("操作失败", { description: getErrorMessage(error, "请稍后重试") });
      }
    },
    [confirm, refreshDetailAndList],
  );

  const approveNode = React.useCallback(
    async (node: WorkflowInstanceNode) => {
      if (!detail) return;
      try {
        await approveWorkflowNode(detail.id, node.key, { approve: true, comment: comment.trim() || "网页审批" });
        toast.success("已同意");
        await refreshDetailAndList(detail.id);
      } catch (error) {
        toast.error("操作失败", { description: getErrorMessage(error, "请稍后重试") });
      } finally {
        setComment("");
      }
    },
    [comment, detail, refreshDetailAndList],
  );

  const rejectNode = React.useCallback(
    async (node: WorkflowInstanceNode) => {
      if (!detail) return;
      try {
        await approveWorkflowNode(detail.id, node.key, { approve: false, comment: comment.trim() || "网页驳回" });
        toast.success("已驳回");
        await refreshDetailAndList(detail.id);
      } catch (error) {
        toast.error("操作失败", { description: getErrorMessage(error, "请稍后重试") });
      } finally {
        setComment("");
      }
    },
    [comment, detail, refreshDetailAndList],
  );

  return (
    <>
      <div className="flex min-h-0 flex-1 flex-col gap-4">
        <Tabs
          value={props.activeTab}
          onValueChange={(tab) => updateParams({ tab: tab === "definitions" ? null : tab, page: 1, status: null })}
          className="flex min-h-0 flex-1"
        >
          <TabsList>
            <TabsTrigger value="definitions">流程定义</TabsTrigger>
            <TabsTrigger value="instances">运行记录</TabsTrigger>
          </TabsList>

          <TabsContent value="definitions" className="flex min-h-0 flex-1 flex-col gap-3">
            <div className="flex items-center gap-2">
              <Input
                value={keywordInput}
                placeholder="搜索流程编码或名称"
                className="max-w-72"
                onChange={(e) => setKeywordInput(e.target.value)}
              />
              <Button variant="outline" onClick={() => updateParams({ keyword: keywordInput || null, page: 1 })}>
                搜索
              </Button>
              <div className="ml-auto">
                <Button onClick={openCreate}>
                  <Play className="size-4" />
                  新建流程
                </Button>
              </div>
            </div>
            <div className="min-h-0 flex-1 overflow-auto">
              {props.definitions.length === 0 ? (
                <EmptyState title={props.keyword ? "没有匹配的流程定义" : "还没有流程定义"} description={props.keyword ? "换个关键词试试" : "点击「新建流程」开始编排"} />
              ) : (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>编码</TableHead>
                      <TableHead>名称</TableHead>
                      <TableHead>状态</TableHead>
                      <TableHead>节点</TableHead>
                      <TableHead>连线</TableHead>
                      <TableHead>更新时间</TableHead>
                      <TableHead className="text-right">操作</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {props.definitions.map((definition) => (
                      <TableRow key={definition.id}>
                        <TableCell className="font-mono text-xs">{definition.code}</TableCell>
                        <TableCell className="font-medium">{definition.name}</TableCell>
                        <TableCell>
                          <Badge variant="outline" className={DEF_STATUS_COLORS[definition.status] ?? "bg-muted text-muted-foreground"}>
                            {definition.status === "ENABLED" ? "已发布" : definition.status === "DISABLED" ? "已停用" : "草稿"}
                          </Badge>
                        </TableCell>
                        <TableCell>{definition.graph.nodes.length}</TableCell>
                        <TableCell>{definition.graph.edges.length}</TableCell>
                        <TableCell className="text-xs text-muted-foreground">
                          {definition.updatedAt ? new Date(definition.updatedAt).toLocaleString() : "-"}
                        </TableCell>
                        <TableCell className="text-right">
                          <div className="flex items-center justify-end gap-1">
                            <Button size="sm" variant="ghost" onClick={() => openEdit(definition)}>
                              编辑
                            </Button>
                            {definition.status === "ENABLED" ? (
                              <Button size="sm" variant="ghost" onClick={() => disableAction(definition)}>
                                停用
                              </Button>
                            ) : definition.status === "DISABLED" ? (
                              <Button size="sm" variant="ghost" onClick={() => publishAction(definition)}>
                                重新发布
                              </Button>
                            ) : (
                              <Button size="sm" variant="ghost" onClick={() => publishAction(definition)}>
                                发布
                              </Button>
                            )}
                            <Button size="sm" variant="ghost" disabled={definition.status !== "ENABLED"} onClick={() => runDefinitionAction(definition)}>
                              运行
                            </Button>
                            <Button size="sm" variant="ghost" onClick={() => removeDefinition(definition)}>
                              删除
                            </Button>
                          </div>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              )}
            </div>
            <Pagination
              total={props.definitionsTotal}
              page={props.page}
              pageSize={props.size}
              itemsText="条定义"
              onPageChange={(page) => updateParams({ page })}
              onPageSizeChange={(size) => updateParams({ size, page: 1 })}
            />
          </TabsContent>

          <TabsContent value="instances" className="flex min-h-0 flex-1 flex-col gap-3">
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" onClick={() => loadInstances(1)}>
                <RefreshCw className="size-4" />
                刷新
              </Button>
              <div className="ml-auto text-xs text-muted-foreground">
                {instancesLoading ? "刷新中…" : `共 ${instancesTotal} 条`}
              </div>
            </div>
            <div className="min-h-0 flex-1 overflow-auto">
              {instances.length === 0 ? (
                <EmptyState title="暂无运行记录" description="在「流程定义」中点击运行后在这里查看" />
              ) : (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>运行号</TableHead>
                      <TableHead>流程</TableHead>
                      <TableHead>状态</TableHead>
                      <TableHead>开始时间</TableHead>
                      <TableHead>结束时间</TableHead>
                      <TableHead className="text-right">操作</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {instances.map((instance) => (
                      <TableRow key={instance.id}>
                        <TableCell className="font-mono text-xs">{instance.id.slice(0, 8)}</TableCell>
                        <TableCell>
                          <div className="font-medium">{instance.name}</div>
                          <div className="font-mono text-xs text-muted-foreground">{instance.code}</div>
                        </TableCell>
                        <TableCell>
                          <Badge variant="outline" className={STATUS_COLORS[instance.status] ?? "bg-muted text-muted-foreground"}>
                            {instance.status}
                          </Badge>
                        </TableCell>
                        <TableCell className="text-xs text-muted-foreground">
                          {instance.startedAt ? new Date(instance.startedAt).toLocaleString() : "-"}
                        </TableCell>
                        <TableCell className="text-xs text-muted-foreground">
                          {instance.finishedAt ? new Date(instance.finishedAt).toLocaleString() : "-"}
                        </TableCell>
                        <TableCell className="text-right">
                          <div className="flex items-center justify-end gap-1">
                            <Button size="sm" variant="ghost" onClick={() => openDetail(instance)}>
                              详情
                            </Button>
                            {(instance.status === "RUNNING" || instance.status === "BLOCKED") && (
                              <Button size="sm" variant="ghost" onClick={() => cancelInstance(instance)}>
                                <Square className="size-3.5" />
                                取消
                              </Button>
                            )}
                          </div>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              )}
            </div>
            <Pagination
              total={instancesTotal}
              page={instancesPage}
              pageSize={20}
              itemsText="条运行"
              showPageSize={false}
              onPageChange={(page) => {
                setInstancesPage(page);
                loadInstances(page);
              }}
            />
          </TabsContent>
        </Tabs>
      </div>

      <WorkflowDefinitionDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        onSaved={() => {
          setDialogOpen(false);
          refresh();
        }}
      />

      <Dialog open={Boolean(detail)} onOpenChange={(open) => !open && setDetail(null)}>
        <DialogContent className="max-h-[85vh] w-[44rem] max-w-[92vw]">
          <DialogHeader>
            <DialogTitle>
              {detail ? `${detail.name}（${detail.code}）` : "运行详情"}
            </DialogTitle>
            <DialogDescription>
              {detail ? `运行号 ${detail.id} · 状态 ${detail.status}` : ""}
            </DialogDescription>
          </DialogHeader>
          {detailLoading && <div className="py-8 text-center text-sm text-muted-foreground">加载中…</div>}
          {detail && (
            <div className="flex max-h-[60vh] min-h-0 flex-col gap-2 overflow-auto pr-1">
              {detail.nodes.map((node) => {
                const Icon = NODE_TYPE_ICON[node.type];
                const blocked = node.status === "BLOCKED";
                return (
                  <div key={node.key} className="flex flex-col gap-2 rounded-xl border p-3">
                    <div className="flex items-center gap-2">
                      <Icon className="size-4 text-muted-foreground" />
                      <span className="font-mono text-xs text-muted-foreground">{node.key}</span>
                      <span className="font-medium">{node.name}</span>
                      <Badge variant="outline" className={NODE_STATUS_COLORS[node.status] ?? "bg-muted text-muted-foreground"}>
                        {node.status}
                      </Badge>
                    </div>
                    {node.status === "RUNNING" && node.type === "AGENT" && (
                      <div className="text-xs text-muted-foreground">智能体执行中…</div>
                    )}
                    {node.error && (
                      <div className="rounded-lg bg-destructive/10 px-2 py-1 text-xs text-destructive">{node.error}</div>
                    )}
                    {node.output && Object.keys(node.output).length > 0 && (
                      <pre className="max-h-32 overflow-auto rounded-lg bg-muted/50 px-2 py-1 text-xs">
                        {JSON.stringify(node.output, null, 2)}
                      </pre>
                    )}
                    {blocked && node.type === "MANUAL" && (
                      <div className="flex items-center gap-2">
                        <Input
                          value={comment}
                          placeholder="审批意见（可选）"
                          onChange={(e) => setComment(e.target.value)}
                        />
                        <Button size="sm" variant="default" onClick={() => approveNode(node)}>
                          同意
                        </Button>
                        <Button size="sm" variant="outline" onClick={() => rejectNode(node)}>
                          驳回
                        </Button>
                      </div>
                    )}
                    {blocked && node.type !== "MANUAL" && (
                      <div className="text-xs text-muted-foreground">等待可用的审批节点…</div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </DialogContent>
      </Dialog>
      <ConfirmDialog />
    </>
  );
}