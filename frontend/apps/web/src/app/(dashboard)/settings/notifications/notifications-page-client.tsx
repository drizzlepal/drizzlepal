"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import { Button } from "@workspace/ui/components/button";
import { Card, CardContent, CardFooter, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { toast } from "@workspace/ui/lib/sonner";
import { isAuthError } from "@workspace/commons/errors";
import { notifySessionExpired } from "@/components/auth-context";
import {
  fetchNotificationPrefs,
  updateNotificationPrefs,
  type NotificationPrefs,
} from "@/lib/client/apis/message-api";

interface PrefRowProps {
  label: string;
  desc: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
  disabled: boolean;
}

function PrefRow({
  label,
  desc,
  checked,
  onChange,
  disabled,
}: PrefRowProps) {
  return (
    <div className="flex items-center justify-between py-4 border-b border-border/60 last:border-b-0">
      <div>
        <p className="text-sm font-medium text-foreground">{label}</p>
        <p className="text-xs text-muted-foreground">{desc}</p>
      </div>
      <Checkbox
        checked={checked}
        onCheckedChange={(next) => onChange(next === true)}
        disabled={disabled}
        className="ml-2"
      />
    </div>
  );
}

export function NotificationsPageClient() {
  const router = useRouter();
  const [prefs, setPrefs] = React.useState<NotificationPrefs>({
    system: true,
    notice: true,
    mention: true,
    like: true,
    commentReply: true,
  });
  const [saving, setSaving] = React.useState(false);
  const [loaded, setLoaded] = React.useState(false);

  React.useEffect(() => {
    let mounted = true;
    fetchNotificationPrefs()
      .then((p) => {
        if (mounted) setPrefs(p);
      })
      .catch((err) => {
        if (isAuthError(err)) {
          toast("登录已过期，请重新登录");
          notifySessionExpired();
          router.push("/login?reason=expired");
        }
        // 首次未获取到偏好时保持默认值（全部开启）
        if (mounted) setLoaded(true);
      })
      .finally(() => {
        if (mounted) setLoaded(true);
      });
    return () => {
      mounted = false;
    };
  }, [router]);

  const handleSave = async () => {
    setSaving(true);
    try {
      await updateNotificationPrefs(prefs);
      toast("通知偏好已保存");
    } catch (err) {
      if (isAuthError(err)) {
        toast("登录已过期，请重新登录");
        notifySessionExpired();
        router.push("/login?reason=expired");
      } else {
        toast("保存失败，请稍后再试");
      }
    } finally {
      setSaving(false);
    }
  };

  const rows: Array<{
    type: keyof NotificationPrefs;
    label: string;
    desc: string;
  }> = [
    {
      type: "system",
      label: "系统消息",
      desc: "平台系统通知、维护公告等",
    },
    {
      type: "notice",
      label: "站内公告",
      desc: "运营发布的站点级公告信息",
    },
    {
      type: "mention",
      label: "@提及",
      desc: "他人在评论或动态中@你",
    },
    {
      type: "like",
      label: "点赞通知",
      desc: "他人点赞你的文章或评论",
    },
    {
      type: "commentReply",
      label: "评论回复",
      desc: "他人回复你的评论",
    },
  ];

  return (
    <Card>
      <CardHeader>
        <CardTitle>通知设置</CardTitle>
        <p className="text-xs text-muted-foreground">
          控制接收哪些类型的站内消息通知。变更后将实时生效。
        </p>
      </CardHeader>
      <CardContent>
        {!loaded ? (
          <div className="h-40 flex items-center justify-center text-muted-foreground">
            加载中…
          </div>
        ) : (
          <form onSubmit={(e) => e.preventDefault()} className="space-y-0">
            {rows.map((row) => (
              <PrefRow
                key={row.type}
                label={row.label}
                desc={row.desc}
                checked={prefs[row.type]}
                onChange={(checked) =>
                  setPrefs((p) => ({ ...p, [row.type]: checked }))
                }
                disabled={saving}
              />
            ))}
          </form>
        )}
      </CardContent>
      <CardFooter>
        <Button
          type="button"
          onClick={handleSave}
          disabled={saving}
          className="w-full"
        >
          {saving ? "保存中…" : "保存设置"}
        </Button>
      </CardFooter>
    </Card>
  );
}
