"use client";

import * as React from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  Bell,
  MessageSquare,
  Palette,
  ShieldCheck,
  UserRound,
} from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";
import { isAuthError, TOKEN_INVALID_MESSAGE } from "@workspace/commons/errors";
import { notifySessionExpired } from "@/components/auth-context";
import { toast } from "@workspace/ui/lib/sonner";
import { fetchProfile, type ProfileDTO } from "@/lib/client/apis/profile-api";
import { AvatarUpload } from "./avatar-upload";
import { ProfileForm } from "./profile-form";
import { PasswordForm } from "./password-form";
import { SessionList } from "./session-list";
import { AppearanceSettingsDrawer } from "@/components/appearance-settings-drawer";
import { MessageListDrawer } from "@/components/message-list-drawer";
import { NotificationPrefsDrawer } from "@/components/notification-prefs-drawer";

type ProfileTab = "profile" | "security";

const TABS: {
  key: ProfileTab;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
}[] = [
  { key: "profile", label: "基本资料", icon: UserRound },
  { key: "security", label: "账号安全", icon: ShieldCheck },
];

/** 登录过期统一处理：提示 + 跳转登录页（reason=expired）。 */
export function handleAuthError(
  err: unknown,
  router: ReturnType<typeof useRouter>,
): boolean {
  if (isAuthError(err)) {
    toast(
      TOKEN_INVALID_MESSAGE.includes("令牌")
        ? "登录已过期，请重新登录"
        : "请先登录",
    );
    notifySessionExpired();
    router.push("/login?reason=expired");
    return true;
  }
  return false;
}

export function ProfilePageClient() {
  const router = useRouter();
  const [profile, setProfile] = React.useState<ProfileDTO | null>(null);
  const [tab, setTab] = React.useState<ProfileTab>("profile");
  const [loadFailed, setLoadFailed] = React.useState(false);
  const [appearanceDrawerOpen, setAppearanceDrawerOpen] = React.useState(false);
  const [messageDrawerOpen, setMessageDrawerOpen] = React.useState(false);
  const [notificationDrawerOpen, setNotificationDrawerOpen] = React.useState(false);

  React.useEffect(() => {
    let mounted = true;
    fetchProfile()
      .then((p) => {
        if (mounted) setProfile(p);
      })
      .catch((err) => {
        if (!handleAuthError(err, router) && mounted) {
          setLoadFailed(true);
          toast("个人资料加载失败，请稍后重试");
        }
      });
    return () => {
      mounted = false;
    };
  }, [router]);

  const displayName = profile?.nickname || profile?.username || "";

  return (
    <div className="min-h-full bg-background text-foreground w-full">
      <div className="mx-auto w-full max-w-3xl px-6 py-10">
        {/* 头部：头像 + 昵称/用户名 */}
        <header className="flex items-center gap-4 pb-8">
          <AvatarUpload
            profile={profile}
            onUpdated={(next) => setProfile(next)}
          />
          <div className="flex flex-col gap-0.5">
            <h1 className="text-dp-lg font-semibold">{displayName}</h1>
            <p className="text-xs text-muted-foreground">
              用户名 {profile?.username ?? "…"}
              {profile?.createdAt
                ? ` · 注册于 ${profile.createdAt.slice(0, 10)}`
                : ""}
            </p>
          </div>
        </header>

        {/* Tab 导航 */}
        <nav
          className="mb-6 flex gap-1 border-b border-border/60"
          aria-label="个人中心导航"
        >
          {TABS.map(({ key, label, icon: Icon }) => (
            <button
              key={key}
              type="button"
              onClick={() => setTab(key)}
              aria-current={tab === key ? "page" : undefined}
              className={cn(
                "flex items-center gap-1.5 border-b-2 px-3 py-2 text-sm transition-colors",
                tab === key
                  ? "border-foreground font-medium text-foreground"
                  : "border-transparent text-muted-foreground hover:text-foreground",
              )}
            >
              <Icon className="size-4" />
              {label}
            </button>
          ))}
        </nav>

        {/* 内容面板 */}
        {loadFailed ? (
          <p className="py-16 text-center text-sm text-muted-foreground">
            资料加载失败，请刷新页面重试
          </p>
        ) : tab === "profile" ? (
          <ProfileForm profile={profile} onUpdated={setProfile} />
        ) : (
          <div className="flex flex-col gap-6">
            <PasswordForm />
            <SessionList />
          </div>
        )}

        {/* 关联入口 */}
        <section className="mt-10 border-t border-border/60 pt-6">
          <div className="grid gap-3 sm:grid-cols-3">
            <QuickLink
              onClick={() => setMessageDrawerOpen(true)}
              icon={MessageSquare}
              title="我的消息"
              desc="站内信与通知"
            />
            <QuickLink
              onClick={() => setNotificationDrawerOpen(true)}
              icon={Bell}
              title="通知偏好"
              desc="按类型开关推送"
            />
            <QuickLink
              onClick={() => setAppearanceDrawerOpen(true)}
              icon={Palette}
              title="外观设置"
              desc="主题与显示"
            />
          </div>
        </section>

        {/* 外观设置抽屉 */}
        <AppearanceSettingsDrawer
          open={appearanceDrawerOpen}
          onOpenChange={setAppearanceDrawerOpen}
        />

        {/* 我的消息抽屉 */}
        <MessageListDrawer
          open={messageDrawerOpen}
          onOpenChange={setMessageDrawerOpen}
        />

        {/* 通知偏好抽屉 */}
        <NotificationPrefsDrawer
          open={notificationDrawerOpen}
          onOpenChange={setNotificationDrawerOpen}
        />
      </div>
    </div>
  );
}

function QuickLink({
  href,
  onClick,
  icon: Icon,
  title,
  desc,
}: {
  href?: string;
  onClick?: () => void;
  icon: React.ComponentType<{ className?: string }>;
  title: string;
  desc: string;
}) {
  const handleClick = (e: React.MouseEvent) => {
    if (href && !onClick) return;
    e.preventDefault();
    onClick?.();
  };

  if (href) {
    return (
      <Link
        href={href}
        className="group flex items-start gap-3 rounded-lg border border-border/60 p-4 transition-colors hover:border-foreground/20 hover:bg-muted/40"
      >
        <Icon className="mt-0.5 size-4 text-muted-foreground group-hover:text-foreground" />
        <span className="flex flex-col gap-0.5">
          <span className="text-sm font-medium">{title}</span>
          <span className="text-xs text-muted-foreground">{desc}</span>
        </span>
      </Link>
    );
  }

  return (
    <button
      type="button"
      onClick={handleClick}
      className="group flex items-start gap-3 rounded-lg border border-border/60 p-4 transition-colors hover:border-foreground/20 hover:bg-muted/40 cursor-pointer"
    >
      <Icon className="mt-0.5 size-4 text-muted-foreground group-hover:text-foreground" />
      <span className="flex flex-col gap-0.5">
        <span className="text-sm font-medium">{title}</span>
        <span className="text-xs text-muted-foreground">{desc}</span>
      </span>
    </button>
  );
}
