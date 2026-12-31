"use client";

import * as React from "react";
import { X } from "lucide-react";

import {
  Drawer,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";
import { Button } from "@workspace/ui/components/button";

import { fetchMessages, type MessageDTO } from "@/lib/client/apis/message-api";
import { MessageList } from "@/components/message-list";

interface MessageListDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

/** 站内信抽屉：在个人中心内弹出查看站内消息，不跳转页面。 */
export function MessageListDrawer({
  open,
  onOpenChange,
}: MessageListDrawerProps) {
  const [messages, setMessages] = React.useState<MessageDTO[]>([]);
  const [total, setTotal] = React.useState(0);
  const [page, setPage] = React.useState(1);
  const [size, setSize] = React.useState(20);
  const [loaded, setLoaded] = React.useState(false);

  React.useEffect(() => {
    if (!open) return;
    let mounted = true;
    fetchMessages({ page, size }).then((result) => {
      if (mounted) {
        setMessages(result.records);
        setTotal(result.total);
        setLoaded(true);
      }
    });
    return () => {
      mounted = false;
    };
  }, [open, page, size]);

  return (
    <Drawer open={open} onOpenChange={onOpenChange} direction="right" dismissible={false}>
      <DrawerContent className="w-full max-w-[80rem] p-0">
        <DrawerHeader className="sr-only">
          <DrawerTitle>我的消息</DrawerTitle>
          <DrawerDescription>站内信与通知</DrawerDescription>
        </DrawerHeader>
        {/* dismissible=false 时 vaul 会拦截内部 setOpen，关闭必须走受控 onOpenChange */}
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label="关闭我的消息"
          className="absolute top-3 right-3 z-10"
          onClick={() => onOpenChange(false)}
        >
          <X className="size-4" />
        </Button>
        <div className="p-6">
          {loaded ? (
            <MessageList
              initialMessages={messages}
              initialTotal={total}
              initialPage={page}
              initialSize={size}
            />
          ) : (
            <div className="p-6 text-muted-foreground">加载中…</div>
          )}
        </div>
      </DrawerContent>
    </Drawer>
  );
}
