"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import { Loader2, MonitorSmartphone } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { Confirm } from "@workspace/ui/components/confirm";
import { Badge } from "@workspace/ui/components/badge";
import { getErrorMessage } from "@workspace/commons/errors";
import { toast } from "@workspace/ui/lib/sonner";
import { fetchSessions, revokeSession, type SessionDTO } from "@/lib/client/apis/profile-api";
import { handleAuthError } from "./profile-page-client";

/** ISO 时间串转可读展示（仅日期 + 时分）。 */
function formatTime(iso?: string | null): string {
  if (!iso) return "—";
  return iso.replace("T", " ").slice(0, 16);
}

export function SessionList() {
  const router = useRouter();
  const [sessions, setSessions] = React.useState<SessionDTO[] | null>(null);
  const [revoking, setRevoking] = React.useState<string | null>(null);
  const [pending, setPending] = React.useState<SessionDTO | null>(null);

  const reload = React.useCallback(() => {
    fetchSessions()
      .then(setSessions)
      .catch((err) => {
        if (!handleAuthError(err, router)) {
          toast(getErrorMessage(err, "会话列表加载失败"));
          setSessions([]);
        }
      });
  }, [router]);

  React.useEffect(() => {
    reload();
  }, [reload]);

  const handleRevoke = async (session: SessionDTO) => {
    setPending(null);
    setRevoking(session.sessionId);
    try {
      await revokeSession(session.sessionId);
      toast("该设备会话已退出");
      reload();
    } catch (err) {
      if (handleAuthError(err, router)) return;
      toast(getErrorMessage(err, "吊销会话失败"));
    } finally {
      setRevoking(null);
    }
  };

  return (
    <Card>
      <CardHeader>
        <CardTitle>登录设备</CardTitle>
        <CardDescription>当前账号的全部活跃登录会话。可疑设备可立即踢出下线。</CardDescription>
      </CardHeader>
      <CardContent>
        {sessions === null ? (
          <div className="flex items-center gap-2 py-8 text-sm text-muted-foreground">
            <Loader2 className="size-4 animate-spin" />
            加载中…
          </div>
        ) : sessions.length === 0 ? (
          <p className="py-8 text-sm text-muted-foreground">暂无活跃会话</p>
        ) : (
          <ul className="flex flex-col divide-y divide-border/60">
            {sessions.map((session) => (
              <li key={session.sessionId} className="flex items-center justify-between gap-3 py-3.5">
                <div className="flex min-w-0 items-start gap-3">
                  <MonitorSmartphone className="mt-0.5 size-4 shrink-0 text-muted-foreground" />
                  <div className="min-w-0">
                    <p className="flex items-center gap-2 text-sm font-medium">
                      {session.deviceType || "未知设备"}
                      {session.current ? <Badge variant="secondary">当前设备</Badge> : null}
                    </p>
                    <p className="truncate text-xs text-muted-foreground">
                      IP {session.clientIp || "—"} · 登录 {formatTime(session.issuedAt)} · 最近活跃{" "}
                      {formatTime(session.lastAccessAt)}
                    </p>
                    {session.userAgent ? (
                      <p className="truncate text-xs text-muted-foreground/80" title={session.userAgent}>
                        {session.userAgent}
                      </p>
                    ) : null}
                  </div>
                </div>
                {!session.current ? (
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={revoking === session.sessionId}
                    onClick={() => setPending(session)}
                  >
                    {revoking === session.sessionId ? (
                      <Loader2 className="size-4 animate-spin" />
                    ) : (
                      "下线"
                    )}
                  </Button>
                ) : null}
              </li>
            ))}
          </ul>
        )}
      </CardContent>

      <Confirm
        open={pending !== null}
        onOpenChange={(open) => {
          if (!open) setPending(null);
        }}
        title="确认将该设备下线？"
        description="该设备上的登录会话将被立即吊销，需重新登录才能继续访问。"
        confirmText="下线"
        confirmVariant="destructive"
        onConfirm={() => pending && void handleRevoke(pending)}
      />
    </Card>
  );
}
