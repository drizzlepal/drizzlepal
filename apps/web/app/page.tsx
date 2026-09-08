"use client";

import { useRouter } from "next/navigation";
import { Shield } from "lucide-react";
import { PageLayout, PageLayoutBody, PageLayoutHeader } from "@workspace/ui/components/page-layout";
import { Button } from "@workspace/ui/components/button";
import { hasAuthCenterAccess, useAuth } from "@/components/auth-context";
import { AppTopNav } from "@/components/app-top-nav";

export default function HomePage() {
  const router = useRouter();
  const { user } = useAuth();
  const canAccessAuthCenter = hasAuthCenterAccess(user);

  return (
    <PageLayout className="min-h-screen">
      <PageLayoutHeader inset={false} className="border-b border-border">
        <AppTopNav />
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
