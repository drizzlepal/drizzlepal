"use client";

import * as React from "react";
import { History, Loader2, RotateCcw } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { useConfirm } from "@workspace/ui/components/confirm";
import { toast } from "@workspace/ui/lib/sonner";
import {
  fetchContentRevisions,
  revertContentRevision,
} from "@/lib/client/apis/content-api";
import { getErrorMessage } from "@workspace/commons/errors";
import type { Content, ContentRevision } from "@workspace/domains-content/domain";
import { formatDateTime, parseDateTime } from "@workspace/commons/utils/date";
import { Permission } from "@/components/permission";

interface ContentRevisionsDialogProps {
  content: Content | null;
  onClose: () => void;
  onReverted: () => void;
}

export function ContentRevisionsDialog({
  content,
  onClose,
  onReverted,
}: ContentRevisionsDialogProps) {
  const [revisions, setRevisions] = React.useState<ContentRevision[]>([]);
  const [loading, setLoading] = React.useState(false);
  const [revertingId, setRevertingId] = React.useState<number | null>(null);
  const { confirm, ConfirmDialog } = useConfirm();

  React.useEffect(() => {
    if (!content) return;
    let cancelled = false;
    setLoading(true);
    setRevisions([]);
    fetchContentRevisions(content.id)
      .then((list) => {
        if (!cancelled) setRevisions(list);
      })
      .catch((error) => {
        if (!cancelled) {
          toast.error("加载修订历史失败", {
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

  const handleRevert = async (rev: ContentRevision) => {
    if (!content) return;
    const ok = await confirm({
      title: "回滚版本",
      description: `确定将内容回滚到 v${rev.revNo} 吗？当前正文将被该版本替换，并新增一条回滚记录。`,
      confirmVariant: "destructive",
      confirmText: "回滚",
    });
    if (!ok) return;
    setRevertingId(rev.revNo);
    try {
      await revertContentRevision(content.id, rev.revNo);
      toast.success("已回滚到指定版本");
      onReverted();
    } catch (error) {
      toast.error("回滚失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    } finally {
      setRevertingId(null);
    }
  };

  return (
    <Dialog open={Boolean(content)} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-xl">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <History className="size-5 text-primary" />
            修订历史
          </DialogTitle>
          <DialogDescription>
            内容「{content?.title}」的所有历史版本，可回滚到任意版本。
          </DialogDescription>
        </DialogHeader>
        <div className="max-h-[24rem] space-y-2 overflow-auto pr-1">
          {loading ? (
            <div className="flex items-center justify-center gap-2 py-6 text-sm text-muted-foreground">
              <Loader2 className="size-4 animate-spin" />
              正在加载修订历史…
            </div>
          ) : revisions.length === 0 ? (
            <p className="py-6 text-center text-sm text-muted-foreground">
              暂无修订记录
            </p>
          ) : (
            revisions.map((rev) => (
              <div
                key={rev.revNo}
                className="flex items-start justify-between gap-3 rounded-md border p-3"
              >
                <div className="min-w-0 space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="text-sm font-semibold">v{rev.revNo}</span>
                    <span className="text-xs text-muted-foreground">
                      {formatDateTime(parseDateTime(rev.createdAt))}
                    </span>
                  </div>
                  {rev.changeNote ? (
                    <p className="truncate text-xs text-muted-foreground">
                      {rev.changeNote}
                    </p>
                  ) : null}
                  <p className="text-xs text-muted-foreground">
                    修订人：{rev.updatedBy}
                  </p>
                </div>
                <Permission resource="api.contents.update">
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={revertingId !== null}
                    onClick={() => {
                      handleRevert(rev).catch(() => undefined);
                    }}
                  >
                    <RotateCcw className="size-3.5" />
                    {revertingId === rev.revNo ? "回滚中…" : "回滚到此版本"}
                  </Button>
                </Permission>
              </div>
            ))
          )}
        </div>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            关闭
          </Button>
        </DialogFooter>
        <ConfirmDialog />
      </DialogContent>
    </Dialog>
  );
}
