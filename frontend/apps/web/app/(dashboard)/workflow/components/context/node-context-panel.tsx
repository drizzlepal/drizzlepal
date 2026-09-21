"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Badge } from "@workspace/ui/components/badge";
import { Input } from "@workspace/ui/components/input";
import { ChevronDown, ChevronRight, Bot, Clock, UserCheck, Webhook, Loader2 } from "lucide-react";
import { NodeTypeIcon, NODE_TYPE_LABELS } from "../shared/workflow-icons";
import { StatusBadge } from "../shared/status-badge";
import { InlineLoading } from "../shared/loading-states";
import type {
  WorkflowInstanceNode,
  WorkflowNodeType,
  AgentContext,
  AgentMessage,
} from "../../lib/workflow-types";

// ==================== Props ====================

interface NodeContextPanelProps {
  node: WorkflowInstanceNode;
  onLoadContext?: (nodeKey: string) => Promise<AgentContext | null>;
  className?: string;
}

// ==================== 主组件 ====================

export function NodeContextPanel({ node, onLoadContext, className }: NodeContextPanelProps) {
  const [agentContext, setAgentContext] = React.useState<AgentContext | null>(null);
  const [loading, setLoading] = React.useState(false);
  const [expanded, setExpanded] = React.useState(true);

  // 懒加载 Agent 上下文
  React.useEffect(() => {
    if (node.nodeType !== "AGENT_ISLAND" || !onLoadContext) return;

    const loadContext = async () => {
      setLoading(true);
      try {
        const context = await onLoadContext(node.nodeKey);
        setAgentContext(context);
      } catch (error) {
        console.error("Failed to load agent context:", error);
      } finally {
        setLoading(false);
      }
    };

    loadContext();
  }, [node.nodeKey, node.nodeType, onLoadContext]);

  return (
    <div className={cn("rounded-lg border", className)}>
      {/* 节点头部 */}
      <div className="flex items-center justify-between border-b p-3">
        <div className="flex items-center gap-2">
          <NodeTypeIcon type={node.nodeType} />
          <span className="font-medium">{node.nodeName}</span>
          <span className="font-mono text-xs text-muted-foreground">{node.nodeKey}</span>
        </div>
        <div className="flex items-center gap-2">
          <StatusBadge status={node.status} />
          <Button
            type="button"
            size="icon"
            variant="ghost"
            className="size-6"
            onClick={() => setExpanded(!expanded)}
          >
            {expanded ? (
              <ChevronDown className="size-4" />
            ) : (
              <ChevronRight className="size-4" />
            )}
          </Button>
        </div>
      </div>

      {/* 展开的内容 */}
      {expanded && (
        <div className="space-y-3 p-3">
          {/* 基本信息 */}
          <NodeBasicInfo node={node} />

          {/* 输出结果 */}
          {node.output && Object.keys(node.output).length > 0 && (
            <div>
              <h4 className="mb-1 text-xs font-medium text-muted-foreground">输出结果</h4>
              <pre className="max-h-32 overflow-auto rounded bg-muted/50 p-2 text-xs">
                {JSON.stringify(node.output, null, 2)}
              </pre>
            </div>
          )}

          {/* 错误信息 */}
          {node.error && (
            <div className="rounded-lg bg-destructive/10 p-2 text-xs text-destructive">
              {node.error}
            </div>
          )}

          {/* Agent 专用上下文 */}
          {node.nodeType === "AGENT_ISLAND" && (
            <AgentContextSection
              context={agentContext}
              loading={loading}
            />
          )}
        </div>
      )}
    </div>
  );
}

// ==================== 节点基本信息 ====================

function NodeBasicInfo({ node }: { node: WorkflowInstanceNode }) {
  return (
    <div className="space-y-1 text-sm">
      <div className="flex justify-between">
        <span className="text-muted-foreground">类型</span>
        <span>{NODE_TYPE_LABELS[node.nodeType]}</span>
      </div>
      <div className="flex justify-between">
        <span className="text-muted-foreground">状态</span>
        <StatusBadge status={node.status} />
      </div>
      {node.startedAt && (
        <div className="flex justify-between">
          <span className="text-muted-foreground">开始时间</span>
          <span className="text-xs">{formatTime(node.startedAt)}</span>
        </div>
      )}
      {node.finishedAt && (
        <div className="flex justify-between">
          <span className="text-muted-foreground">结束时间</span>
          <span className="text-xs">{formatTime(node.finishedAt)}</span>
        </div>
      )}
      {node.attempts !== undefined && node.attempts > 0 && (
        <div className="flex justify-between">
          <span className="text-muted-foreground">尝试次数</span>
          <span>{node.attempts}</span>
        </div>
      )}
    </div>
  );
}

// ==================== Agent 上下文部分 ====================

interface AgentContextSectionProps {
  context: AgentContext | null;
  loading: boolean;
}

function AgentContextSection({ context, loading }: AgentContextSectionProps) {
  const [activeTab, setActiveTab] = React.useState<"messages" | "tools" | "config">("messages");
  const [searchQuery, setSearchQuery] = React.useState("");
  const [messagesPage, setMessagesPage] = React.useState(1);
  const messagesPerPage = 10;

  if (loading) {
    return <InlineLoading text="加载 Agent 上下文..." />;
  }

  if (!context) {
    return (
      <div className="text-sm text-muted-foreground">
        暂无 Agent 上下文数据
      </div>
    );
  }

  // 过滤消息
  const filteredMessages = context.messages?.filter(
    (msg) =>
      !searchQuery ||
      msg.content.toLowerCase().includes(searchQuery.toLowerCase()) ||
      msg.role.toLowerCase().includes(searchQuery.toLowerCase())
  ) ?? [];

  // 分页
  const totalPages = Math.ceil(filteredMessages.length / messagesPerPage);
  const pagedMessages = filteredMessages.slice(
    (messagesPage - 1) * messagesPerPage,
    messagesPage * messagesPerPage
  );

  return (
    <div className="space-y-3">
      <h4 className="text-xs font-medium text-muted-foreground">Agent 执行详情</h4>

      {/* 标签页 */}
      <div className="flex gap-1 border-b">
        <TabButton
          active={activeTab === "messages"}
          onClick={() => setActiveTab("messages")}
          badge={context.messages?.length}
        >
          消息
        </TabButton>
        <TabButton
          active={activeTab === "tools"}
          onClick={() => setActiveTab("tools")}
          badge={context.tools?.length}
        >
          工具
        </TabButton>
        <TabButton
          active={activeTab === "config"}
          onClick={() => setActiveTab("config")}
        >
          配置
        </TabButton>
      </div>

      {/* 消息标签页 */}
      {activeTab === "messages" && (
        <div className="space-y-2">
          <Input
            placeholder="搜索消息..."
            value={searchQuery}
            onChange={(e) => {
              setSearchQuery(e.target.value);
              setMessagesPage(1);
            }}
            className="h-8"
          />
          <div className="max-h-64 space-y-2 overflow-auto">
            {pagedMessages.length > 0 ? (
              pagedMessages.map((msg, index) => (
                <MessageCard key={index} message={msg} />
              ))
            ) : (
              <p className="text-sm text-muted-foreground">无消息</p>
            )}
          </div>
          {totalPages > 1 && (
            <div className="flex items-center justify-between text-xs text-muted-foreground">
              <span>
                第 {messagesPage}/{totalPages} 页
              </span>
              <div className="flex gap-1">
                <Button
                  size="sm"
                  variant="outline"
                  disabled={messagesPage === 1}
                  onClick={() => setMessagesPage(messagesPage - 1)}
                >
                  上一页
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  disabled={messagesPage === totalPages}
                  onClick={() => setMessagesPage(messagesPage + 1)}
                >
                  下一页
                </Button>
              </div>
            </div>
          )}
        </div>
      )}

      {/* 工具标签页 */}
      {activeTab === "tools" && (
        <div className="max-h-64 space-y-2 overflow-auto">
          {context.tools && context.tools.length > 0 ? (
            context.tools.map((tool, index) => (
              <ToolCard key={index} tool={tool} />
            ))
          ) : (
            <p className="text-sm text-muted-foreground">无工具调用</p>
          )}
        </div>
      )}

      {/* 配置标签页 */}
      {activeTab === "config" && (
        <div className="space-y-2 text-sm">
          {context.systemPrompt && (
            <div>
              <span className="text-muted-foreground">系统提示词:</span>
              <pre className="mt-1 max-h-32 overflow-auto rounded bg-muted/50 p-2 text-xs">
                {context.systemPrompt}
              </pre>
            </div>
          )}
          {context.model && (
            <div className="flex justify-between">
              <span className="text-muted-foreground">模型</span>
              <span className="font-mono text-xs">{context.model}</span>
            </div>
          )}
          {context.tokenUsage && (
            <div className="flex justify-between">
              <span className="text-muted-foreground">Token 用量</span>
              <span className="font-mono text-xs">
                {context.tokenUsage.totalTokens ?? 0}
                {context.tokenUsage.promptTokens !== undefined && (
                  <span className="text-muted-foreground">
                    {" "}({context.tokenUsage.promptTokens} + {context.tokenUsage.completionTokens ?? 0})
                  </span>
                )}
              </span>
            </div>
          )}
          {context.cost !== undefined && (
            <div className="flex justify-between">
              <span className="text-muted-foreground">费用</span>
              <span className="font-mono text-xs">${context.cost.toFixed(4)}</span>
            </div>
          )}
          {context.duration !== undefined && (
            <div className="flex justify-between">
              <span className="text-muted-foreground">耗时</span>
              <span>{(context.duration / 1000).toFixed(2)}s</span>
            </div>
          )}
        </div>
      )}
    </div>
  );
}

// ==================== 辅助组件 ====================

function TabButton({
  active,
  onClick,
  badge,
  children,
}: {
  active: boolean;
  onClick: () => void;
  badge?: number;
  children: React.ReactNode;
}) {
  return (
    <button
      type="button"
      className={cn(
        "px-3 py-2 text-xs font-medium border-b-2 transition-colors",
        active
          ? "border-primary text-primary"
          : "border-transparent text-muted-foreground hover:text-foreground"
      )}
      onClick={onClick}
    >
      {children}
      {badge !== undefined && badge > 0 && (
        <Badge variant="secondary" className="ml-1 text-xs">
          {badge}
        </Badge>
      )}
    </button>
  );
}

function MessageCard({ message }: { message: AgentMessage }) {
  const roleColors: Record<string, string> = {
    system: "bg-muted text-muted-foreground",
    user: "bg-blue-500/10 text-blue-500",
    assistant: "bg-violet-500/10 text-violet-500",
    tool: "bg-amber-500/10 text-amber-500",
  };

  return (
    <div className="rounded-lg border p-2">
      <div className="mb-1 flex items-center justify-between">
        <Badge variant="outline" className={cn(roleColors[message.role])}>
          {message.role}
        </Badge>
        {message.tokenCount !== undefined && (
          <span className="text-xs text-muted-foreground">
            {message.tokenCount} tokens
          </span>
        )}
      </div>
      <p className="text-xs whitespace-pre-wrap">{message.content}</p>
      {message.timestamp && (
        <p className="mt-1 text-xs text-muted-foreground">
          {formatTime(message.timestamp)}
        </p>
      )}
    </div>
  );
}

function ToolCard({ tool }: { tool: { name: string; description?: string; input?: unknown; output?: unknown } }) {
  const [expanded, setExpanded] = React.useState(false);

  return (
    <div className="rounded-lg border p-2">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Webhook className="size-4 text-muted-foreground" />
          <span className="text-sm font-medium">{tool.name}</span>
        </div>
        <Button
          size="sm"
          variant="ghost"
          className="h-6 px-2"
          onClick={() => setExpanded(!expanded)}
        >
          {expanded ? "收起" : "详情"}
        </Button>
      </div>
      {tool.description && (
        <p className="mt-1 text-xs text-muted-foreground">{tool.description}</p>
      )}
      {expanded && (
        <div className="mt-2 space-y-2">
          {tool.input !== undefined && (
            <div>
              <span className="text-xs text-muted-foreground">输入:</span>
              <pre className="mt-1 max-h-24 overflow-auto rounded bg-muted/50 p-2 text-xs">
                {JSON.stringify(tool.input, null, 2)}
              </pre>
            </div>
          )}
          {tool.output !== undefined && (
            <div>
              <span className="text-xs text-muted-foreground">输出:</span>
              <pre className="mt-1 max-h-24 overflow-auto rounded bg-muted/50 p-2 text-xs">
                {JSON.stringify(tool.output, null, 2)}
              </pre>
            </div>
          )}
        </div>
      )}
    </div>
  );
}

// ==================== 工具函数 ====================

function formatTime(timestamp: string | null | undefined): string {
  if (!timestamp) return "-";
  try {
    const date = new Date(timestamp);
    return date.toLocaleString("zh-CN", {
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit",
    });
  } catch {
    return timestamp;
  }
}
