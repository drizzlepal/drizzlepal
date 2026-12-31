"use client";

import * as React from "react";
import { Archive, ArchiveRestore, MessageSquare, Plus, Trash2 } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { Badge } from "@workspace/ui/components/badge";
import { toast } from "@workspace/ui/lib/sonner";
import { useConfirm } from "@workspace/ui/components/confirm";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  archiveSession,
  createSession,
  deleteSession,
  fetchSessions,
  restoreSession,
} from "@/lib/client/apis/agentic-api";
import type { Provider, Session } from "@workspace/domains-agentic/domain";
import type { SessionFormState } from "@workspace/domains-agentic/application";
import { EMPTY_SESSION_FORM } from "@workspace/domains-agentic/application";

interface SessionListProps {
  providers: Provider[];
  sessions: Session[];
  activeSessionId: string | null;
  onSelect: (session: Session) => void;
  onSessionsChanged: () => void;
}

export function SessionList({
  providers,
  sessions,
  activeSessionId,
  onSelect,
  onSessionsChanged,
}: SessionListProps) {
  const [creating, setCreating] = React.useState(false);
  const [form, setForm] = React.useState<SessionFormState>(EMPTY_SESSION_FORM);
  const [saving, setSaving] = React.useState(false);
  const [statusFilter, setStatusFilter] = React.useState<string>("ACTIVE");
  const { confirm, ConfirmDialog } = useConfirm();

  React.useEffect(() => {
    if (!form.providerId && providers.length > 0) {
      const first = providers[0];
      if (first) {
        setForm((prev) => ({
          ...prev,
          providerId: first.id,
          model: first.defaultModel ?? "",
        }));
      }
    }
  }, [providers, form.providerId]);

  const handleCreate = async () => {
    const title = form.title.trim() || "新会话";
    if (!form.providerId) {
      toast.error("请先配置模型提供商");
      return;
    }
    setSaving(true);
    try {
      const session = await createSession({
        title,
        providerId: form.providerId,
        model: form.model || null,
      });
      toast.success("会话已创建");
      setCreating(false);
      setForm(EMPTY_SESSION_FORM);
      onSessionsChanged();
      onSelect(session);
    } catch (error) {
      toast.error("创建失败", { description: getErrorMessage(error, "请稍后重试") });
    } finally {
      setSaving(false);
    }
  };

  const handleArchive = async (session: Session) => {
    const ok = await confirm({
      title: "归档会话",
      description: `确定要归档「${session.title}」吗？归档后可在筛选中查看。`,
      confirmText: "归档",
    });
    if (!ok) return;
    try {
      await archiveSession(session.id);
      toast.success("会话已归档");
      onSessionsChanged();
    } catch (error) {
      toast.error("归档失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  };

  const handleRestore = async (session: Session) => {
    try {
      await restoreSession(session.id);
      toast.success("会话已恢复");
      onSessionsChanged();
    } catch (error) {
      toast.error("恢复失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  };

  const handleDelete = async (session: Session) => {
    const ok = await confirm({
      title: "删除会话",
      description: `确定要删除「${session.title}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    try {
      await deleteSession(session.id);
      toast.success("会话已删除");
      onSessionsChanged();
    } catch (error) {
      toast.error("删除失败", { description: getErrorMessage(error, "请稍后重试") });
    }
  };

  return (
    <div className="flex h-full flex-col border-r" data-testid="session-list">
      <div className="shrink-0 space-y-2 border-b p-3">
        <Button
          className="w-full"
          onClick={() => setCreating(true)}
          data-testid="session-create-button"
        >
          <Plus />
          新会话
        </Button>
        <Select value={statusFilter} onValueChange={setStatusFilter}>
          <SelectTrigger className="w-full" data-testid="session-status-filter">
            <SelectValue placeholder="状态筛选" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="ACTIVE">活跃</SelectItem>
            <SelectItem value="ARCHIVED">已归档</SelectItem>
          </SelectContent>
        </Select>
      </div>

      <div className="min-h-0 flex-1 overflow-auto" data-testid="session-items">
        {sessions.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center text-center text-muted-foreground">
            <MessageSquare className="mb-2 size-8" />
            <p className="text-sm">暂无会话</p>
            <p className="mt-1 text-xs">点击「新会话」开始对话</p>
          </div>
        ) : (
          sessions.map((session) => (
            <div
              key={session.id}
              className={`group flex cursor-pointer items-start gap-2 border-b px-3 py-2.5 transition-colors hover:bg-muted/50 ${
                session.id === activeSessionId ? "bg-muted" : ""
              }`}
              onClick={() => onSelect(session)}
              data-testid={`session-item-${session.id}`}
            >
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2">
                  <span className="truncate text-sm font-medium">{session.title}</span>
                  {session.status === "ARCHIVED" && (
                    <Badge variant="secondary" className="shrink-0 text-xs">
                      归档
                    </Badge>
                  )}
                </div>
                <div className="mt-0.5 flex items-center gap-2 text-xs text-muted-foreground">
                  <span>{session.messageCount} 条消息</span>
                  {session.model && <span className="truncate">{session.model}</span>}
                </div>
              </div>
              <div className="flex shrink-0 gap-0.5 opacity-0 transition-opacity group-hover:opacity-100">
                {session.status === "ACTIVE" ? (
                  <Button
                    variant="ghost"
                    size="icon"
                    className="size-6"
                    title="归档"
                    onClick={(e) => {
                      e.stopPropagation();
                      void handleArchive(session);
                    }}
                  >
                    <Archive className="size-3.5" />
                  </Button>
                ) : (
                  <Button
                    variant="ghost"
                    size="icon"
                    className="size-6"
                    title="恢复"
                    onClick={(e) => {
                      e.stopPropagation();
                      void handleRestore(session);
                    }}
                  >
                    <ArchiveRestore className="size-3.5" />
                  </Button>
                )}
                <Button
                  variant="ghost"
                  size="icon"
                  className="size-6 text-destructive hover:text-destructive"
                  title="删除"
                  onClick={(e) => {
                    e.stopPropagation();
                    void handleDelete(session);
                  }}
                >
                  <Trash2 className="size-3.5" />
                </Button>
              </div>
            </div>
          ))
        )}
      </div>

      {creating && (
        <div className="shrink-0 space-y-2 border-t p-3" data-testid="session-create-form">
          <Input
            placeholder="会话标题（可选）"
            value={form.title}
            onChange={(e) => setForm((prev) => ({ ...prev, title: e.target.value }))}
            onKeyDown={(e) => {
              if (e.key === "Enter") void handleCreate();
            }}
            autoFocus
            data-testid="session-title-input"
          />
          <Select
            value={form.providerId}
            onValueChange={(value) => {
              const provider = providers.find((p) => p.id === value);
              setForm((prev) => ({
                ...prev,
                providerId: value,
                model: provider?.defaultModel ?? "",
              }));
            }}
          >
            <SelectTrigger className="w-full" data-testid="session-provider-select">
              <SelectValue placeholder="选择模型提供商" />
            </SelectTrigger>
            <SelectContent>
              {providers.map((provider) => (
                <SelectItem key={provider.id} value={provider.id}>
                  {provider.name}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          <Input
            placeholder="模型名称（可选）"
            value={form.model}
            onChange={(e) => setForm((prev) => ({ ...prev, model: e.target.value }))}
            data-testid="session-model-input"
          />
          <div className="flex gap-2">
            <Button
              variant="outline"
              className="flex-1"
              onClick={() => {
                setCreating(false);
                setForm(EMPTY_SESSION_FORM);
              }}
            >
              取消
            </Button>
            <Button
              className="flex-1"
              onClick={() => void handleCreate()}
              disabled={saving}
              data-testid="session-create-confirm"
            >
              {saving ? "创建中…" : "创建"}
            </Button>
          </div>
        </div>
      )}

      <ConfirmDialog />
    </div>
  );
}
