"use client";

import * as React from "react";
import { Bot, Send, User } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { fetchSession, sendMessage } from "@/lib/client/apis/agentic-api";
import type { Session, SessionMessage } from "@workspace/domains-agentic/domain";

interface ChatPanelProps {
  session: Session | null;
  onSessionUpdated: () => void;
}

export function ChatPanel({ session, onSessionUpdated }: ChatPanelProps) {
  const [messages, setMessages] = React.useState<SessionMessage[]>([]);
  const [input, setInput] = React.useState("");
  const [sending, setSending] = React.useState(false);
  const [loading, setLoading] = React.useState(false);

  React.useEffect(() => {
    if (!session) {
      setMessages([]);
      return;
    }
    setLoading(true);
    fetchSession(session.id)
      .then((detail) => {
        setMessages(detail.messages ?? []);
      })
      .catch((error) => {
        toast.error("加载消息失败", {
          description: getErrorMessage(error, "请稍后重试"),
        });
      })
      .finally(() => setLoading(false));
  }, [session?.id]);

  const handleSend = async () => {
    const content = input.trim();
    if (!content || !session) return;
    setSending(true);
    setInput("");
    try {
      await sendMessage({
        sessionId: session.id,
        providerId: session.providerId,
        model: session.model ?? undefined,
        content,
      });
      const detail = await fetchSession(session.id);
      setMessages(detail.messages ?? []);
      onSessionUpdated();
    } catch (error) {
      toast.error("发送失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
      setInput(content);
    } finally {
      setSending(false);
    }
  };

  if (!session) {
    return (
      <div className="flex h-full items-center justify-center text-center text-muted-foreground">
        <div>
          <Bot className="mx-auto mb-3 size-10" />
          <p className="text-sm">选择或创建一个会话开始对话</p>
        </div>
      </div>
    );
  }

  return (
    <div className="flex h-full flex-col" data-testid="chat-panel">
      <div className="flex shrink-0 items-center justify-between border-b px-6 py-3">
        <div>
          <h2 className="text-sm font-semibold">{session.title}</h2>
          <p className="text-xs text-muted-foreground">
            {session.model || "默认模型"} · {messages.length} 条消息
          </p>
        </div>
        <Badge status={session.status} />
      </div>

      <div className="min-h-0 flex-1 space-y-4 overflow-auto px-6 py-5" data-testid="chat-messages">
        {loading ? (
          <div className="flex h-full items-center justify-center text-sm text-muted-foreground">
            加载中…
          </div>
        ) : messages.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center text-center text-muted-foreground">
            <Bot className="mb-3 size-10" />
            <p className="text-sm">开始新的对话</p>
            <p className="mt-1 text-sm">在下方输入内容发送第一条消息</p>
          </div>
        ) : (
          messages.map((message) => (
            <div
              key={message.id}
              className={`flex gap-3 ${message.role === "USER" ? "flex-row-reverse" : ""}`}
            >
              <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-muted">
                {message.role === "USER" ? <User className="size-4" /> : <Bot className="size-4" />}
              </span>
              <div
                className={`max-w-[42rem] whitespace-pre-wrap rounded-lg px-3 py-2 text-sm ${
                  message.role === "USER"
                    ? "bg-primary text-primary-foreground"
                    : "border bg-card"
                }`}
              >
                {message.content}
              </div>
            </div>
          ))
        )}
      </div>

      <div className="flex shrink-0 items-center gap-2 border-t px-6 py-3">
        <Input
          placeholder="输入消息，回车发送"
          value={input}
          onChange={(event) => setInput(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === "Enter" && !event.shiftKey) {
              event.preventDefault();
              void handleSend();
            }
          }}
          disabled={sending}
          data-testid="chat-input"
        />
        <Button
          onClick={() => void handleSend()}
          disabled={sending || !input.trim()}
          data-testid="chat-send"
        >
          <Send />
          {sending ? "发送中…" : "发送"}
        </Button>
      </div>
    </div>
  );
}

function Badge({ status }: { status: Session["status"] }) {
  const map = {
    ACTIVE: { label: "活跃", variant: "default" as const },
    ARCHIVED: { label: "已归档", variant: "secondary" as const },
    DELETED: { label: "已删除", variant: "destructive" as const },
  };
  const { label, variant } = map[status] ?? map.ACTIVE;
  return (
    <span
      className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ${
        variant === "default"
          ? "bg-primary/10 text-primary"
          : variant === "secondary"
            ? "bg-muted text-muted-foreground"
            : "bg-destructive/10 text-destructive"
      }`}
    >
      {label}
    </span>
  );
}
