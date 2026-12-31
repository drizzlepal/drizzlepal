"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Textarea } from "@workspace/ui/components/textarea";
import { Card, CardContent, CardFooter, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { toast } from "@workspace/ui/lib/sonner";
import { isAuthError } from "@workspace/commons/errors";
import { notifySessionExpired } from "@/components/auth-context";
import { sendMessage } from "@/lib/client/apis/message-api";
import Link from "next/link";

export function MessageComposeClient() {
  const router = useRouter();
  const [receiverId, setReceiverId] = React.useState("");
  const [content, setContent] = React.useState("");
  const [type, setType] = React.useState("NOTICE");
  const [submitting, setSubmitting] = React.useState(false);

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    const nextReceiverId = receiverId.trim();
    const nextContent = content.trim();
    if (!nextReceiverId || !nextContent) {
      toast("接收方 ID 和内容均不能为空");
      return;
    }
    setSubmitting(true);
    try {
      await sendMessage({
        receiverId: nextReceiverId,
        content: nextContent,
        type: type || undefined,
      });
      toast("站内信已发送");
      setReceiverId("");
      setContent("");
    } catch (err) {
      if (isAuthError(err)) {
        toast("登录已过期，请重新登录");
        notifySessionExpired();
        router.push("/login?reason=expired");
      } else {
        toast("发送失败，请稍后再试");
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Card>
      <CardHeader>
        <CardTitle>发送站内信</CardTitle>
        <p className="text-xs text-muted-foreground">
          向指定用户发送站内消息。发送后对方将在「消息中心」看到新消息。
        </p>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="flex flex-col gap-2">
            <label className="text-sm font-medium text-foreground">
              接收方用户 ID
            </label>
            <Input
              value={receiverId}
              onChange={(e) => setReceiverId(e.target.value)}
              placeholder="例如 user_123"
              disabled={submitting}
            />
          </div>
          <div className="flex flex-col gap-2">
            <label className="text-sm font-medium text-foreground">
              消息内容
            </label>
            <Textarea
              value={content}
              onChange={(e) => setContent(e.target.value)}
              placeholder="输入消息内容（最多 1024 字符）"
              rows={4}
              disabled={submitting}
              maxLength={1024}
            />
            <p className="text-xs text-muted-foreground">
              {content.length}/1024 字符
            </p>
          </div>
          <div className="flex flex-col gap-2">
            <label className="text-sm font-medium text-foreground">
              消息类型
            </label>
            <Input
              value={type}
              onChange={(e) => setType(e.target.value)}
              placeholder="NOTICE"
              disabled={submitting}
            />
          </div>
        </form>
      </CardContent>
      <CardFooter>
        <div className="flex items-center gap-3">
          <Button type="submit" disabled={submitting} className="w-full">
            {submitting ? "发送中…" : "发送站内信"}
          </Button>
          <Link
            href="/messages"
            className="text-sm text-muted-foreground hover:text-primary transition-colors"
          >
            ← 返回消息中心
          </Link>
        </div>
      </CardFooter>
    </Card>
  );
}
