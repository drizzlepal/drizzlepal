"use client";

import * as React from "react";
import { Bot, Send, User } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { getErrorMessage } from "@workspace/commons/errors";
import { sendChatMessage } from "@/lib/agentic-api";
import type { ChatMessage, Provider } from "@workspace/domains-agentic/domain";

interface ChatPanelProps {
  providers: Provider[];
}

export function ChatPanel({ providers }: ChatPanelProps) {
  const [providerId, setProviderId] = React.useState("");
  const [model, setModel] = React.useState("");
  const [messages, setMessages] = React.useState<ChatMessage[]>([]);
  const [input, setInput] = React.useState("");
  const [sending, setSending] = React.useState(false);

  React.useEffect(() => {
    if (!providers.some((p) => p.id === providerId)) {
      const first = providers[0];
      setProviderId(first?.id ?? "");
      setModel(first?.defaultModel ?? "");
    }
  }, [providers, providerId]);

  const selected = providers.find((p) => p.id === providerId);

  const handleSend = async () => {
    const content = input.trim();
    if (!content) return;
    setMessages((prev) => [...prev, { id: `u-${Date.now()}`, role: "user", content }]);
    setInput("");
    setSending(true);
    try {
      const reply = await sendChatMessage(providerId, model, content);
      setMessages((prev) => [...prev, reply]);
    } catch (error) {
      setMessages((prev) => [
        ...prev,
        {
          id: `a-${Date.now()}`,
          role: "assistant",
          content: `（对话后端尚未接入：${getErrorMessage(error, "暂不可用")}）`,
        },
      ]);
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="flex h-full flex-col">
      <div className="flex shrink-0 items-center gap-2 border-b px-6 py-3">
        <span className="text-sm text-muted-foreground">模型</span>
        <Select
          value={providerId}
          onValueChange={(value) => {
            setProviderId(value);
            setModel(providers.find((p) => p.id === value)?.defaultModel ?? "");
          }}
        >
          <SelectTrigger className="w-56" data-testid="chat-provider-select">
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
          className="w-56"
          placeholder="模型名称"
          value={model}
          onChange={(event) => setModel(event.target.value)}
          data-testid="chat-model-input"
        />
        {selected?.defaultModel && (
          <span className="text-sm text-muted-foreground">默认：{selected.defaultModel}</span>
        )}
      </div>

      <div className="min-h-0 flex-1 space-y-4 overflow-auto px-6 py-5" data-testid="chat-messages">
        {messages.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center text-center text-muted-foreground">
            <Bot className="mb-3 size-10" />
            <p className="text-sm">开始新的对话</p>
            <p className="mt-1 text-sm">选择一个模型提供商后输入内容</p>
          </div>
        ) : (
          messages.map((message) => (
            <div
              key={message.id}
              className={`flex gap-3 ${message.role === "user" ? "flex-row-reverse" : ""}`}
            >
              <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-muted">
                {message.role === "user" ? <User className="size-4" /> : <Bot className="size-4" />}
              </span>
              <div
                className={`max-w-[42rem] whitespace-pre-wrap rounded-lg px-3 py-2 text-sm ${
                  message.role === "user"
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
          data-testid="chat-input"
        />
        <Button onClick={() => void handleSend()} disabled={sending} data-testid="chat-send">
          <Send />
          {sending ? "发送中…" : "发送"}
        </Button>
      </div>
    </div>
  );
}
