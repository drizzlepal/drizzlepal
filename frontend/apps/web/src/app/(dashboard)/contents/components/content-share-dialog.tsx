"use client";

import * as React from "react";
import { Check, Copy, Loader2 } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { toast } from "@workspace/ui/lib/sonner";
import { createContentShare } from "@/lib/client/apis/content-api";
import { getErrorMessage } from "@workspace/commons/errors";
import type { Content } from "@workspace/domains-content/domain";
import type { ShareResponse } from "@workspace/domains-content/application";
import { formatDateTime, parseDateTime } from "@workspace/commons/utils/date";
import { toSameOriginShareUrl } from "@/lib/utils/share-url";

function toAbsoluteShareUrl(shareUrl: string): string {
  if (typeof window === "undefined") {
    return shareUrl;
  }
  return toSameOriginShareUrl(shareUrl, window.location.origin);
}

interface ContentShareDialogProps {
  content: Content | null;
  onClose: () => void;
}

export function ContentShareDialog({
  content,
  onClose,
}: ContentShareDialogProps) {
  const [share, setShare] = React.useState<ShareResponse | null>(null);
  const [loading, setLoading] = React.useState(false);
  const [copied, setCopied] = React.useState(false);

  React.useEffect(() => {
    if (!content) return;
    let cancelled = false;
    setLoading(true);
    setShare(null);
    createContentShare(content.id)
      .then((result) => {
        if (!cancelled) setShare(result);
      })
      .catch((error) => {
        if (!cancelled) {
          toast.error("创建分享失败", {
            description: getErrorMessage(error, "请稍后重试"),
          });
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [content]);

  const handleCopy = async () => {
    if (!share?.shareUrl) return;
    await navigator.clipboard.writeText(toAbsoluteShareUrl(share.shareUrl));
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1500);
  };

  return (
    <Dialog open={Boolean(content)} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>公开分享</DialogTitle>
          <DialogDescription>
            生成一个公开访问链接，任何人可通过该链接查看内容
            「{content?.title}」。
          </DialogDescription>
        </DialogHeader>
        <div className="grid gap-4">
          {loading ? (
            <div className="flex items-center justify-center gap-2 py-6 text-sm text-muted-foreground">
              <Loader2 className="size-4 animate-spin" />
              正在生成分享链接…
            </div>
          ) : share ? (
            <>
              <div className="space-y-1.5">
                <p className="text-xs font-medium text-muted-foreground">分享链接</p>
                <div className="flex items-center gap-2">
                  <code className="min-w-0 flex-1 truncate rounded-md border bg-muted px-2.5 py-2 text-xs">
                    {toAbsoluteShareUrl(share.shareUrl)}
                  </code>
                  <Button variant="outline" size="icon" onClick={handleCopy}>
                    {copied ? (
                      <Check className="size-4 text-emerald-600" />
                    ) : (
                      <Copy className="size-4" />
                    )}
                  </Button>
                </div>
              </div>
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="space-y-1.5">
                  <p className="text-xs font-medium text-muted-foreground">令牌</p>
                  <p className="font-mono text-sm break-all">{share.token}</p>
                </div>
                <div className="space-y-1.5">
                  <p className="text-xs font-medium text-muted-foreground">过期时间</p>
                  <p className="text-sm">
                    {formatDateTime(parseDateTime(share.expiresAt))}
                  </p>
                </div>
              </div>
            </>
          ) : (
            <p className="py-6 text-center text-sm text-muted-foreground">
              生成分享链接失败
            </p>
          )}
        </div>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            关闭
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
