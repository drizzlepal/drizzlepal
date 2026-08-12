"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import { ChevronDown, LayoutGrid, LogIn, LogOut, Settings2, Shield, CalendarClock, FileText } from "lucide-react";
import { PageLayout, PageLayoutBody, PageLayoutHeader } from "@workspace/ui/components/page-layout";
import { Button } from "@workspace/ui/components/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@workspace/ui/components/dropdown-menu";
import { NavBar } from "@workspace/ui/components/navbar";
import { ThemeToggle } from "@workspace/ui/components/theme-toggle";
import { hasAuthCenterAccess, useAuth } from "@/components/auth-context";

const TOP_NAV_ITEMS = [
  { id: "auth", label: "认证中心", href: "/auth" },
  { id: "schedules", label: "日程管理", href: "/schedules" },
  { id: "contents", label: "内容管理", href: "/contents" },
  { id: "tags", label: "标签", href: "/tags" },
];

export default function HomePage() {
  const router = useRouter();
  const { user, hydrated, logout } = useAuth();
  const canAccessAuthCenter = hasAuthCenterAccess(user);

  const handleLogout = React.useCallback(async () => {
    await logout();
    router.replace("/");
  }, [logout, router]);

  return (
    <PageLayout className="min-h-screen">
      <PageLayoutHeader inset={false} className="border-b border-border">
        <NavBar
          items={hydrated && user && canAccessAuthCenter ? TOP_NAV_ITEMS : []}
          activeId={hydrated && user && canAccessAuthCenter ? "auth" : undefined}
          onNavigate={(id) =>
            router.push(
              id === "auth" ? "/auth" : id === "schedules" ? "/schedules" : id === "contents" ? "/contents" : "/tags",
            )
          }
          brand={
            <div className="flex min-w-0 items-center gap-3">
              <LayoutGrid className="size-5 shrink-0" />
              <div className="min-w-0">
                <div className="truncate text-[0.9375rem] font-semibold tracking-[-0.02em]">
                  DrizzlePal
                </div>
              </div>
            </div>
          }
          actions={
            <>
              <ThemeToggle />
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <Button variant="outline" aria-label="用户菜单">
                    <Settings2 className="size-4" />
                    <ChevronDown className="size-4 text-muted-foreground" />
                  </Button>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end" className="w-72 min-w-72">
                  <DropdownMenuLabel className="px-2.5 py-2">
                    <div className="flex flex-col gap-1">
                      <span className="text-sm font-medium">
                        {user?.username ?? "访客"}
                      </span>
                      <span className="text-xs font-normal text-muted-foreground">
                        系统级操作
                      </span>
                    </div>
                  </DropdownMenuLabel>
                  <DropdownMenuSeparator />
                  {!user ? (
                    <DropdownMenuItem onSelect={() => router.push("/login")}>
                      <LogIn className="size-4" />
                      登录
                    </DropdownMenuItem>
                  ) : (
                    <>
                      {canAccessAuthCenter && (
                        <DropdownMenuItem onSelect={() => router.push("/auth")}>
                          <Shield className="size-4" />
                          进入认证中心
                        </DropdownMenuItem>
                      )}
                      {canAccessAuthCenter && (
                        <DropdownMenuItem onSelect={() => router.push("/schedules")}>
                          <CalendarClock className="size-4" />
                          进入日程管理
                        </DropdownMenuItem>
                      )}
                      {canAccessAuthCenter && (
                        <DropdownMenuItem onSelect={() => router.push("/contents")}>
                          <FileText className="size-4" />
                          进入内容管理
                        </DropdownMenuItem>
                      )}
                      {canAccessAuthCenter && (
                        <DropdownMenuItem onSelect={() => router.push("/tags")}>
                          <LayoutGrid className="size-4" />
                          进入标签管理
                        </DropdownMenuItem>
                      )}
                      <DropdownMenuItem variant="destructive" onSelect={handleLogout}>
                        <LogOut className="size-4" />
                        退出登录
                      </DropdownMenuItem>
                    </>
                  )}
                </DropdownMenuContent>
              </DropdownMenu>
            </>
          }
          className="h-16 shrink-0 rounded-none border-x-0 border-t-0 border-b border-border px-5 shadow-none"
        />
      </PageLayoutHeader>
      <PageLayoutBody>
        <main className="flex min-h-full items-center justify-center px-8 py-16">
          <div className="mx-auto flex w-full max-w-3xl flex-col items-center gap-6 text-center">
            <div className="flex size-16 items-center justify-center rounded-3xl border border-border">
              <Shield className="size-8 text-primary" />
            </div>
            <div className="space-y-3">
              <h1 className="text-4xl font-semibold tracking-[-0.03em]">统一认证与权限入口</h1>
              <p className="mx-auto max-w-2xl text-base leading-7 text-muted-foreground">
                这里是系统首页。登录后，如果当前用户具备认证相关权限，顶部会显示“认证中心”，也可以在系统下拉中进入后台。
              </p>
            </div>
            <div className="flex flex-wrap items-center justify-center gap-3">
              {user ? (
                canAccessAuthCenter ? (
                  <Button onClick={() => router.push("/auth")}>进入认证中心</Button>
                ) : (
                  <Button variant="outline" disabled>
                    当前账号暂无认证中心权限
                  </Button>
                )
              ) : (
                <Button onClick={() => router.push("/login")}>登录</Button>
              )}
            </div>
          </div>
        </main>
      </PageLayoutBody>
    </PageLayout>
  );
}
