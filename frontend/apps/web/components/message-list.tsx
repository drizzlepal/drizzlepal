"use client";

import { useRouter, usePathname } from "next/navigation";
import * as React from "react";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { Pagination } from "@workspace/ui/components/pagination";
import { toast } from "@workspace/ui/lib/sonner";
import { cn } from "@workspace/ui/lib/utils";
import { isAuthError } from "@workspace/commons/errors";
import {
  markAllMessagesRead,
  markMessageRead,
  type MessageDTO,
} from "@/lib/message-api";

export interface MessageListProps {
  initialMessages: MessageDTO[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
}

type ReadTab = "all" | "unread" | "read";

function formatTime(value: string): string {
  return new Date(value).toLocaleString("zh-CN", {
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export function MessageList({
  initialMessages,
  initialTotal,
  initialPage,
  initialSize,
}: MessageListProps) {
  const router = useRouter();
  const pathname = usePathname();

  const [messages, setMessages] = React.useState<MessageDTO[]>(
    initialMessages,
  );
  const [total, setTotal] = React.useState(initialTotal);
  const [page, setPage] = React.useState(initialPage);
  const [size, setSize] = React.useState(initialSize);
  const [tab, setTab] = React.useState<ReadTab>("all");
  const [pendingRead, setPendingRead] = React.useState<Set<string>>(
    new Set(),
  );
  const [markingAll, setMarkingAll] = React.useState(false);

  React.useEffect(() => {
    setMessages(initialMessages);
    setTotal(initialTotal);
    setPage(initialPage);
    setSize(initialSize);
  }, [initialMessages, initialTotal, initialPage, initialSize]);

  const filtered = messages.filter((m) => {
    if (tab === "unread") return !m.readStatus;
    if (tab === "read") return m.readStatus;
    return true;
  });

  const unreadCount = messages.filter((m) => !m.readStatus).length;

  const handleMarkRead = async (messageId: string) => {
    setPendingRead((prev) => new Set(prev).add(messageId));
    try {
      const updated = await markMessageRead(messageId);
      setMessages((rows) =>
        rows.map((m) =>
          m.id === messageId ? { ...m, readStatus: updated.readStatus } : m,
        ),
      );
      toast("已标记为已读");
    } catch (err) {
      if (isAuthError(err)) {
        toast("登录已过期，请重新登录");
        router.push("/login?reason=expired");
      } else {
        toast("标记失败，请稍后再试");
      }
    } finally {
      setPendingRead((prev) => {
        const next = new Set(prev);
        next.delete(messageId);
        return next;
      });
    }
  };

  const handleMarkAllRead = async () => {
    setMarkingAll(true);
    try {
      await markAllMessagesRead();
      setMessages((rows) => rows.map((m) => ({ ...m, readStatus: true })));
      toast(`全部已读`);
    } catch (err) {
      if (isAuthError(err)) {
        toast("登录已过期，请重新登录");
        router.push("/login?reason=expired");
      } else {
        toast("标记失败，请稍后再试");
      }
    } finally {
      setMarkingAll(false);
    }
  };

  const handlePageChange = (nextPage: number) => {
    setPage(nextPage);
    const params = new URLSearchParams(window.location.search);
    params.set("page", String(nextPage));
    params.set("size", String(size));
    router.push(`${pathname}?${params.toString()}`);
  };

  const handlePageSizeChange = (nextSize: number) => {
    setSize(nextSize);
    const params = new URLSearchParams(window.location.search);
    params.set("page", "1");
    params.set("size", String(nextSize));
    router.push(`${pathname}?${params.toString()}`);
  };

  return (
    <div className="message-list flex flex-col gap-4">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-base font-semibold text-foreground">站内消息</h2>
          <p className="text-xs text-muted-foreground">
            共 {total} 条，未读 {unreadCount} 条
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() => handleMarkAllRead()}
            disabled={markingAll || unreadCount === 0}
          >
            {markingAll ? "标记中..." : "标全部已读"}
          </Button>
        </div>
      </div>

      <div className="flex gap-1 border-b border-border pb-1">
        {(["all", "unread", "read"] as const).map((value) => {
          const label =
            value === "all"
              ? "全部"
              : value === "unread"
                ? "未读"
                : "已读";
          const count =
            value === "all"
              ? messages.length
              : value === "unread"
                ? unreadCount
                : messages.length - unreadCount;
          return (
            <Button
              key={value}
              variant={tab === value ? "default" : "outline"}
              size="sm"
              className="h-[2.25rem] px-3 text-[0.8125rem]"
              onClick={() => setTab(value)}
            >
              {label}
              {value !== "all" && count > 0 && (
                <Badge variant="outline" className="ml-1 h-5 w-5 px-1.5 text-[0.6875rem]">
                  {count}
                </Badge>
              )}
            </Button>
          );
        })}
      </div>

      <div className="flex flex-col gap-2">
        {filtered.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-8 text-center text-muted-foreground">
            {tab === "unread" ? (
              <>
                <span className="text-xs">暂无未读消息</span>
              </>
            ) : tab === "read" ? (
              <>
                <span className="text-xs">暂无已读消息</span>
              </>
            ) : (
              <>
                <span className="text-xs">暂无消息</span>
              </>
            )}
          </div>
        ) : (
          filtered.map((message) => (
            <div
              key={message.id}
              className={cn(
                "flex items-center justify-between gap-3 p-3 rounded-lg border border-border/50 hover:bg-accent/50 transition-colors",
                !message.readStatus && "bg-accent/30",
              )}
            >
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2 mb-1">
                  <span className="text-xs font-medium text-foreground truncate">
                    {message.type}
                  </span>
                  {!message.readStatus && (
                    <Badge variant="outline" className="h-5 w-5 px-1.5 text-[0.6875rem]">
                      未读
                    </Badge>
                  )}
                  <span className="ml-auto text-xs text-muted-foreground">
                    {formatTime(message.createdAt)}
                  </span>
                </div>
                <p className="text-sm text-foreground line-clamp-2 break-words">
                  {message.content}
                </p>
                {message.relatedId && (
                  <p className="mt-1 text-xs text-muted-foreground">
                    关联 ID：{message.relatedId}
                  </p>
                )}
              </div>
              {!message.readStatus ? (
                <Button
                  variant="outline"
                  size="sm"
                  disabled={pendingRead.has(message.id)}
                  onClick={() => handleMarkRead(message.id)}
                  className="h-[2.25rem] shrink-0 text-[0.75rem]"
                >
                  {pendingRead.has(message.id) ? "中..." : "标已读"}
                </Button>
              ) : (
                <span className="text-xs text-muted-foreground">已读</span>
              )}
            </div>
          ))
        )}
      </div>

      {total > 0 && (
        <Pagination
          total={total}
          page={page}
          pageSize={size}
          onPageChange={handlePageChange}
          onPageSizeChange={handlePageSizeChange}
          itemsText="条消息"
          showPageSize
        />
      )}
    </div>
  );
}
