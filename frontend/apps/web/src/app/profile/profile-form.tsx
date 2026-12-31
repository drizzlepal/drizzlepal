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
import { updateProfile, type ProfileDTO } from "@/lib/client/apis/profile-api";
import { handleAuthError } from "./profile-page-client";

export function ProfileForm({
  profile,
  onUpdated,
}: {
  profile: ProfileDTO | null;
  onUpdated: (profile: ProfileDTO) => void;
}) {
  const router = useRouter();
  const [nickname, setNickname] = React.useState("");
  const [email, setEmail] = React.useState("");
  const [mobile, setMobile] = React.useState("");
  const [bio, setBio] = React.useState("");
  const [hydrated, setHydrated] = React.useState(false);
  const [saving, setSaving] = React.useState(false);

  React.useEffect(() => {
    if (profile && !hydrated) {
      setNickname(profile.nickname ?? "");
      setEmail(profile.email ?? "");
      setMobile(profile.mobile ?? "");
      setBio(profile.bio ?? "");
      setHydrated(true);
    }
  }, [profile, hydrated]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!profile) return;
    setSaving(true);
    try {
      const updated = await updateProfile({
        nickname: nickname.trim() || null,
        email: email.trim() || null,
        mobile: mobile.trim() || null,
        bio: bio.trim() || null,
      });
      onUpdated(updated);
      toast("个人资料已保存");
    } catch (err) {
      if (handleAuthError(err, router)) return;
      toast(getErrorMessage(err, "保存失败，请稍后重试"));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Card>
      <CardHeader>
        <CardTitle>基本资料</CardTitle>
        <CardDescription>昵称与联系方式用于站内展示；用户名是登录标识，不可修改。</CardDescription>
      </CardHeader>
      <CardContent>
        <form className="flex flex-col gap-4" onSubmit={handleSubmit}>
          <div className="grid gap-2">
            <Label htmlFor="profile-username">用户名</Label>
            <Input id="profile-username" value={profile?.username ?? ""} disabled readOnly />
          </div>
          <div className="grid gap-2">
            <Label htmlFor="profile-nickname">昵称</Label>
            <Input
              id="profile-nickname"
              value={nickname}
              onChange={(e) => setNickname(e.target.value)}
              maxLength={64}
              placeholder="展示用昵称，留空则显示用户名"
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="grid gap-2">
              <Label htmlFor="profile-email">邮箱</Label>
              <Input
                id="profile-email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                maxLength={128}
                placeholder="name@example.com"
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="profile-mobile">手机号</Label>
              <Input
                id="profile-mobile"
                value={mobile}
                onChange={(e) => setMobile(e.target.value)}
                maxLength={32}
                placeholder="选填"
              />
            </div>
          </div>
          <div className="grid gap-2">
            <Label htmlFor="profile-bio">个人简介</Label>
            <textarea
              id="profile-bio"
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              maxLength={500}
              rows={3}
              placeholder="介绍一下自己（最多 500 字）"
              className="flex w-full rounded-md border border-input bg-transparent px-3 py-2 text-sm shadow-xs placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring/50 disabled:cursor-not-allowed disabled:opacity-50"
            />
          </div>
          <div>
            <Button type="submit" disabled={saving}>
              {saving ? (
                <>
                  <Loader2 className="size-4 animate-spin" />
                  保存中…
                </>
              ) : (
                "保存修改"
              )}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  );
}
