"use client";

/**
 * AGENT_ISLAND 节点的配置字段组（island* 前缀字段）。
 * 由 node-config-fields 分发渲染。
 */
import { Input } from "@workspace/ui/components/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Textarea } from "@workspace/ui/components/textarea";
import type { WorkflowNodeConfig } from "@workspace/domains-workflow/domain";

export function AgentIslandConfigFields({
  config,
  onChange,
}: {
  config: WorkflowNodeConfig;
  onChange: (patch: Record<string, unknown>) => void;
}) {
  return (
        <div className="space-y-3 max-h-[60vh] overflow-auto">
          <div>
            <label className="mb-1 block text-xs font-medium">
              目标 <span className="text-destructive">*</span>
            </label>
            <Textarea
              value={config.islandGoal ?? ""}
              placeholder="分析数据质量异常，判断根因并尝试自动修复"
              rows={3}
              onChange={(e) => onChange({ islandGoal: e.target.value })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">运行时</label>
            <Select
              value={config.islandRuntime ?? "pi"}
              onValueChange={(v: string) => onChange({ islandRuntime: v })}
            >
              <SelectTrigger className="w-40">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {["pi", "langgraph", "openhands"].map((r) => (
                  <SelectItem key={r} value={r}>
                    {r}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">系统提示词</label>
            <Textarea
              value={config.islandSystemPrompt ?? ""}
              placeholder="系统级提示词"
              rows={2}
              onChange={(e) => onChange({ islandSystemPrompt: e.target.value })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">允许的工具</label>
            <Input
              value={(config.islandAllowedTools as string[] | undefined)?.join(",") ?? ""}
              placeholder="read_file,run_sql,web_search"
              onChange={(e) =>
                onChange({
                  islandAllowedTools: e.target.value
                    .split(/[,，]/)
                    .map((s) => s.trim())
                    .filter(Boolean),
                })
              }
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">禁止的工具</label>
            <Input
              value={(config.islandDeniedTools as string[] | undefined)?.join(",") ?? ""}
              placeholder="delete_table,drop_database"
              onChange={(e) =>
                onChange({
                  islandDeniedTools: e.target.value
                    .split(/[,，]/)
                    .map((s) => s.trim())
                    .filter(Boolean),
                })
              }
            />
          </div>
          <div className="grid grid-cols-2 gap-2">
            <div>
              <label className="mb-1 block text-xs font-medium">最大迭代数</label>
              <Input
                type="number"
                min={1}
                value={config.islandMaxIterations ?? 30}
                onChange={(e) => onChange({ islandMaxIterations: Number(e.target.value) || 30 })}
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium">超时（秒）</label>
              <Input
                type="number"
                min={1}
                value={config.islandTimeoutSeconds ?? 900}
                onChange={(e) => onChange({ islandTimeoutSeconds: Number(e.target.value) || 900 })}
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium">最大成本</label>
              <Input
                type="number"
                step={0.1}
                min={0.1}
                value={config.islandMaxCostUsd ?? 5}
                onChange={(e) => onChange({ islandMaxCostUsd: Number(e.target.value) || 5 })}
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium">最大子Agent深度</label>
              <Input
                type="number"
                min={0}
                value={config.islandMaxSubagentDepth ?? 2}
                onChange={(e) => onChange({ islandMaxSubagentDepth: Number(e.target.value) || 2 })}
              />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">幂等性键</label>
            <Input
              value={config.islandIdempotencyKey ?? ""}
              placeholder="${workflow_run_id}-${node_id}"
              onChange={(e) => onChange({ islandIdempotencyKey: e.target.value })}
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">约束违规策略</label>
            <Select
              value={config.islandOnConstraintViolation ?? "fail"}
              onValueChange={(v: string) => onChange({ islandOnConstraintViolation: v })}
            >
              <SelectTrigger className="w-40">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="fail">直接失败</SelectItem>
                <SelectItem value="best_effort_return">尝试返回当前最佳结果</SelectItem>
              </SelectContent>
            </Select>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium">降级节点</label>
            <Input
              value={config.islandFallbackNode ?? ""}
              placeholder="escalate_to_human"
              onChange={(e) => onChange({ islandFallbackNode: e.target.value })}
            />
            <p className="mt-1 text-xs text-muted-foreground">触达约束上限时跳转的节点 key</p>
          </div>
        </div>
      );
}
