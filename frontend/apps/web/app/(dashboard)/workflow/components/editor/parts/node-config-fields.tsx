"use client";

/**
 * 各节点类型的配置表单字段集合（NodeConfigFields）。
 * 由 NodeConfigPanel 渲染，按节点类型分发到对应字段组。
 */
import { Input } from "@workspace/ui/components/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Textarea } from "@workspace/ui/components/textarea";
import type {
  WorkflowNodeConfig,
  WorkflowNodeType,
} from "@workspace/domains-workflow/domain";
import { AgentIslandConfigFields } from "./agent-island-fields";

export function NodeConfigFields({
  type,
  config,
  onChange,
}: {
  type: WorkflowNodeType;
  config: WorkflowNodeConfig;
  onChange: (patch: Record<string, unknown>) => void;
}) {
  switch (type) {
    case "STATIC_TASK":
      return (
        <div className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium">执行器</label>
            <Select
              value={config.executor ?? "http"}
              onValueChange={(v: string) => onChange({ executor: v })}
            >
              <SelectTrigger className="w-40">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {["shell", "sql", "python", "http", "container"].map((e) => (
                  <SelectItem key={e} value={e}>
                    {e.toUpperCase()}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">命令 / 镜像</label>
            <Input
              value={config.command ?? config.image ?? ""}
              placeholder={config.executor === "container" ? "nginx:latest" : "script.sh --arg=value"}
              onChange={(e) => onChange({ [config.executor === "container" ? "image" : "command"]: e.target.value })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">超时（秒）</label>
            <Input
              type="number"
              min={1}
              value={config.timeoutSeconds ?? 60}
              onChange={(e) => onChange({ timeoutSeconds: Number(e.target.value) || 60 })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">重试次数</label>
            <Input
              type="number"
              min={0}
              value={config.retry ?? 0}
              onChange={(e) => onChange({ retry: Number(e.target.value) || 0 })}
            />
          </div>
        </div>
      );
    case "BOUNDED_FOREACH":
      return (
        <div className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium">
              迭代项表达式 <span className="text-destructive">*</span>
            </label>
            <Input
              value={typeof config.foreachItems === "string" ? config.foreachItems : JSON.stringify(config.foreachItems ?? [])}
              placeholder="${upstream.output.partition_list}"
              onChange={(e) => onChange({ foreachItems: e.target.value })}
            />
            <p className="mt-1 text-xs text-muted-foreground">支持模板表达式，求值后必须为有限列表</p>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">模板节点</label>
            <Input
              value={config.foreachTemplateNode ?? ""}
              placeholder="process_one_partition"
              onChange={(e) => onChange({ foreachTemplateNode: e.target.value })}
            />
            <p className="mt-1 text-xs text-muted-foreground">引用 node_templates 中的模板节点 key</p>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">最大并行度</label>
            <Input
              type="number"
              min={1}
              value={config.foreachMaxParallel ?? 8}
              onChange={(e) => onChange({ foreachMaxParallel: Number(e.target.value) || 8 })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">硬性上限</label>
            <Input
              type="number"
              min={1}
              value={config.foreachHardCap ?? 1000}
              onChange={(e) => onChange({ foreachHardCap: Number(e.target.value) || 1000 })}
            />
            <p className="mt-1 text-xs text-muted-foreground">防御性上限，防止上游异常导致无限展开</p>
          </div>
        </div>
      );
    case "BOUNDED_RETRY_LOOP":
      return (
        <div className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium">模板节点</label>
            <Input
              value={config.retryBody ?? ""}
              placeholder="call_external_api"
              onChange={(e) => onChange({ retryBody: e.target.value })}
            />
            <p className="mt-1 text-xs text-muted-foreground">引用 node_templates 中的模板节点 key</p>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">重试条件</label>
            <Input
              value={config.retryCondition ?? ""}
              placeholder="result.status != 'success'"
              onChange={(e) => onChange({ retryCondition: e.target.value })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">最大重试次数</label>
            <Input
              type="number"
              min={1}
              value={config.retryMaxIterations ?? 3}
              onChange={(e) => onChange({ retryMaxIterations: Number(e.target.value) || 3 })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">退避策略</label>
            <Select
              value={config.retryBackoff ?? "exponential"}
              onValueChange={(v: string) => onChange({ retryBackoff: v })}
            >
              <SelectTrigger className="w-40">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {["exponential", "linear", "fixed"].map((b) => (
                  <SelectItem key={b} value={b}>
                    {b}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
        </div>
      );
    case "CONDITIONAL_BRANCH":
      return (
        <div className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium">
              条件表达式 <span className="text-destructive">*</span>
            </label>
            <Input
              value={config.branchCondition ?? ""}
              placeholder="${upstream.output.error_rate} > 0.05"
              onChange={(e) => onChange({ branchCondition: e.target.value })}
            />
            <p className="mt-1 text-xs text-muted-foreground">求值为 true/false，实际路由由发出的 conditional 边承担</p>
          </div>
        </div>
      );
    case "AGENT_ISLAND":
      return <AgentIslandConfigFields config={config} onChange={onChange} />;
    case "MANUAL":
      return (
        <div className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium">
              审批标题 <span className="text-destructive">*</span>
            </label>
            <Input
              value={config.manualTitle ?? ""}
              placeholder="同意发布吗？"
              onChange={(e) => onChange({ manualTitle: e.target.value })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">审批人</label>
            <Input
              value={(config.manualAssignees as string[] | undefined)?.join(",") ?? ""}
              placeholder="admin,user1（逗号分隔）"
              onChange={(e) =>
                onChange({
                  manualAssignees: e.target.value
                    .split(/[,，]/)
                    .map((s) => s.trim())
                    .filter(Boolean),
                })
              }
            />
            <p className="mt-1 text-xs text-muted-foreground">留空则任意用户可审批</p>
          </div>
        </div>
      );
    case "DELAY":
      return (
        <div className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium">
              等待时间（秒） <span className="text-destructive">*</span>
            </label>
            <Input
              type="number"
              min={0}
              value={config.delaySeconds ?? 0}
              placeholder="60"
              onChange={(e) => onChange({ delaySeconds: Number(e.target.value) || 0 })}
            />
            <p className="mt-1 text-xs text-muted-foreground">流程将暂停此时间后继续执行</p>
          </div>
        </div>
      );
    case "HTTP":
      return (
        <div className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium">
              请求配置 <span className="text-destructive">*</span>
            </label>
            <div className="flex gap-2">
              <Select
                value={config.httpMethod ?? "GET"}
                onValueChange={(v: string) => onChange({ httpMethod: v })}
              >
                <SelectTrigger className="w-28">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {["GET", "POST", "PUT", "DELETE", "PATCH"].map((m) => (
                    <SelectItem key={m} value={m}>
                      {m}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
              <Input
                value={config.httpUrl ?? ""}
                placeholder="https://example.com/api"
                onChange={(e) => onChange({ httpUrl: e.target.value })}
              />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">超时时间（秒）</label>
            <Input
              type="number"
              min={1}
              value={config.httpTimeout ?? 60}
              placeholder="60"
              onChange={(e) => onChange({ httpTimeout: Number(e.target.value) || 60 })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">请求体</label>
            <Textarea
              value={typeof config.httpBody === "string" ? (config.httpBody as string) : JSON.stringify(config.httpBody ?? {})}
              placeholder='{"key": "value"}'
              rows={3}
              onChange={(e) => onChange({ httpBody: e.target.value })}
            />
            <p className="mt-1 text-xs text-muted-foreground">JSON 格式，留空则不发送请求体</p>
          </div>
        </div>
      );
  }
}
