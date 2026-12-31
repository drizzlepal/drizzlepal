"use client";

import { Mail } from "lucide-react";
import { useRouter, usePathname } from "next/navigation";
import * as React from "react";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { Pagination } from "@workspace/ui/components/pagination";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import { toast } from "@workspace/ui/lib/sonner";
import { cn } from "@workspace/ui/lib/utils";
import { isAuthError } from "@workspace/commons/errors";
import { notifySessionExpired } from "@/components/auth-context";
import {
  markAllMessagesRead,
  markMessageRead,
  type MessageDTO,
} from "@/lib/client/apis/message-api";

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
        notifySessionExpired();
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
        notifySessionExpired();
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
    <div className="message-list flex h-full min-h-0 flex-col gap-4">
      {/* 顶部：标题 + 标全部已读 */}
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

      {/* 标签页筛选 */}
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

      {/* 分页在顶部（参考用户管理模块） */}
      {total > 0 && (
        <Pagination
          className="shrink-0"
          total={total}
          page={page}
          pageSize={size}
          onPageChange={handlePageChange}
          onPageSizeChange={handlePageSizeChange}
          itemsText="条消息"
          showPageSize
        />
      )}

      {/* 表格区域 */}
      <div className="min-h-0 flex-1">
        <Table
          containerClassName="h-full"
          className={filtered.length === 0 ? "h-full" : undefined}
        >
          <TableHeader>
            <TableRow>
              <TableHead>类型</TableHead>
              <TableHead>内容</TableHead>
              <TableHead>时间</TableHead>
              <TableHead className="w-24">状态</TableHead>
              <TableHead className="text-center" fixedRight>
                操作
              </TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <DataTableState
              loading={false}
              isEmpty={filtered.length === 0}
              colSpan={5}
              emptyTitle={
                tab === "unread"
                  ? "暂无未读消息"
                  : tab === "read"
                    ? "暂无已读消息"
                    : "暂无消息"
              }
              emptyDescription="当前没有可展示的消息。"
              emptyIcon={<Mail className="text-muted-foreground" />}
            >
              {filtered.map((message) => (
                <TableRow key={message.id}>
                  <TableCell className="font-medium text-[0.8125rem]">
                    {message.type}
                  </TableCell>
                  <TableCell className="max-w-48 truncate" title={message.content}>
                    {message.content}
                  </TableCell>
                  <TableCell className="text-[0.8125rem] text-muted-foreground">
                    {formatTime(message.createdAt)}
                  </TableCell>
                  <TableCell className="text-center">
                    {!message.readStatus ? (
                      <Badge variant="outline" className="h-5 w-5 px-1.5 text-[0.6875rem]">
                        未读
                      </Badge>
                    ) : (
                      <span className="text-xs text-muted-foreground">已读</span>
                    )}
                  </TableCell>
                  <TableCell fixedRight>
                    <div className="flex items-center justify-center gap-1">
                      {!message.readStatus ? (
                        <TableRowAction
                          icon={<Mail className="size-4" />}
                          label="标已读"
                          disabled={pendingRead.has(message.id)}
                          onClick={() => handleMarkRead(message.id)}
                          className={cn(
                            pendingRead.has(message.id)
                              ? "opacity-50 cursor-not-allowed"
                              : undefined,
                          )}
                        />
                      ) : null}
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </DataTableState>
          </TableBody>
        </Table>
      </div>
    </div>
  );
}
