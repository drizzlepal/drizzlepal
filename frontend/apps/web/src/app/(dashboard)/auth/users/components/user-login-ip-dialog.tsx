"use client";

// 用户级登录 IP 白名单对话框：在用户管理里给单个用户配置登录 IP 限制。
// 与系统设置里的全局白名单是「与」关系——系统白名单先过，再看该用户自己的列表。

import * as React from "react";
import { ShieldCheck } from "lucide-react";
import { Input } from "@workspace/ui/components/input";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import type { AdminUser } from "@workspace/domains-auth/domain";
import { fetchUserSettingForUser, updateUserSettingForUser } from "@/lib/client/apis/settings-api";

/** 与后端 AuthAppServiceImpl 中的设置键保持一致。 */
export const LOGIN_IP_WHITELIST_KEY = "auth.security.loginIpWhitelist";

interface UserLoginIpDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  user: AdminUser | null;
}

export function UserLoginIpDialog({ open, onOpenChange, user }: UserLoginIpDialogProps) {
  const [value, setValue] = React.useState("");
  const [loading, setLoading] = React.useState(false);
  const [saving, setSaving] = React.useState(false);

  React.useEffect(() => {
    if (!open || !user) return;
    let cancelled = false;
    setLoading(true);
    setValue("");
    fetchUserSettingForUser(user.id, LOGIN_IP_WHITELIST_KEY)
      .then((entry) => {
        if (cancelled) return;
        const raw = entry?.value;
        setValue(typeof raw === "string" ? raw : raw == null ? "" : String(raw));
      })
      .catch((error) => {
        if (cancelled) return;
        // 用户还没有该设置项时后端可能返回空值，忽略即可，不要让对话框报错
        toast.error(getErrorMessage(error) || "读取用户登录 IP 配置失败");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [open, user]);

  const handleSave = async (nextValue: string) => {
    if (!user) return;
    setSaving(true);
    try {
      await updateUserSettingForUser(user.id, LOGIN_IP_WHITELIST_KEY, nextValue);
      toast.success(nextValue.trim() ? "登录 IP 白名单已保存" : "已清空，该用户不再单独限制登录 IP");
      onOpenChange(false);
    } catch (error) {
      toast.error(getErrorMessage(error) || "保存失败");
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <ShieldCheck className="size-4 text-primary" />
            登录 IP 白名单
          </DialogTitle>
          <DialogDescription>
            {user
              ? `限制「${user.username}」只能从指定 IP 登录；留空表示沿用系统设置里的全局白名单。`
              : "限制用户只能从指定 IP 登录"}
          </DialogDescription>
        </DialogHeader>

        <div className="grid gap-3">
          <Input
            value={value}
            disabled={loading || saving}
            placeholder="如 10.0.0.0/8,192.168.1.10,2001:db8::/32,172.16.0.1-172.16.255.254"
            onChange={(event) => setValue(event.target.value)}
          />
          <p className="text-xs leading-relaxed text-muted-foreground">
            支持精确 IP、CIDR 网段（<code>10.0.0.0/8</code>）与 IPv4 闭区间（
            <code>172.16.0.1-172.16.0.9</code>），多个用逗号分隔。系统设置里的全局白名单始终生效，
            两者是「与」关系：只有同时命中才允许登录。
          </p>
        </div>

        <div className="flex items-center justify-end">
          <button
            type="button"
            disabled={loading || saving || !value}
            onClick={() => void handleSave("")}
            className="text-xs text-muted-foreground underline-offset-4 hover:text-foreground hover:underline disabled:opacity-50"
          >
            清空限制（沿用系统白名单）
          </button>
        </div>

        <DialogFooter>
          <DialogFooterActions
            saving={saving}
            canSubmit={!loading}
            onCancel={() => onOpenChange(false)}
            onSave={() => void handleSave(value.trim())}
          />
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
