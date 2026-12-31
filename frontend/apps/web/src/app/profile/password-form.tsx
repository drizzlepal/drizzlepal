"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import { Loader2 } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { Input } from "@workspace/ui/components/input";
import { Label } from "@workspace/ui/components/label";
import { getErrorMessage } from "@workspace/commons/errors";
import { toast } from "@workspace/ui/lib/sonner";
import { changePassword } from "@/lib/client/apis/profile-api";
import { handleAuthError } from "./profile-page-client";

export function PasswordForm() {
  const router = useRouter();
  const [oldPassword, setOldPassword] = React.useState("");
  const [newPassword, setNewPassword] = React.useState("");
  const [confirmPassword, setConfirmPassword] = React.useState("");
  const [saving, setSaving] = React.useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (newPassword.length < 8) {
      toast("新密码长度需为 8-64 位");
      return;
    }
    if (newPassword !== confirmPassword) {
      toast("两次输入的新密码不一致");
      return;
    }
    setSaving(true);
    try {
      await changePassword(oldPassword, newPassword);
      toast("密码已修改，其他设备已退出登录");
      // 清空表单避免误提交
      setOldPassword("");
      setNewPassword("");
      setConfirmPassword("");
    } catch (err) {
      if (handleAuthError(err, router)) return;
      toast(getErrorMessage(err, "修改密码失败"));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Card>
      <CardHeader>
        <CardTitle>修改密码</CardTitle>
        <CardDescription>修改成功后，其他设备的登录会话将被吊销并需重新登录；当前设备保持登录。</CardDescription>
      </CardHeader>
      <CardContent>
        <form className="flex max-w-md flex-col gap-4" onSubmit={handleSubmit}>
          <div className="grid gap-2">
            <Label htmlFor="password-old">旧密码</Label>
            <Input
              id="password-old"
              type="password"
              value={oldPassword}
              onChange={(e) => setOldPassword(e.target.value)}
              autoComplete="current-password"
              required
            />
          </div>
          <div className="grid gap-2">
            <Label htmlFor="password-new">新密码（8-64 位）</Label>
            <Input
              id="password-new"
              type="password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              autoComplete="new-password"
              minLength={8}
              maxLength={64}
              required
            />
          </div>
          <div className="grid gap-2">
            <Label htmlFor="password-confirm">确认新密码</Label>
            <Input
              id="password-confirm"
              type="password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              autoComplete="new-password"
              required
            />
          </div>
          <div>
            <Button type="submit" disabled={saving}>
              {saving ? (
                <>
                  <Loader2 className="size-4 animate-spin" />
                  提交中…
                </>
              ) : (
                "修改密码"
              )}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  );
}
