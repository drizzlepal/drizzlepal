import { Suspense } from "react";
import { ShieldCheck } from "lucide-react";
import { LoginForm } from "./components/login-form";
import { TestAccountsNote } from "./components/test-accounts-note";

export default function LoginPage() {
  return (
    <main className="flex min-h-screen items-center justify-center px-6 py-16 w-full">
      <div className="w-full max-w-sm rounded-3xl border border-border bg-card p-8 shadow-sm">
        <div className="mb-8 flex flex-col items-center gap-3 text-center">
          <div className="flex size-12 items-center justify-center rounded-2xl bg-primary/12 text-primary">
            <ShieldCheck className="size-6" />
          </div>
          <div>
            <h1 className="text-xl font-semibold tracking-[-0.02em]">
              认证管理
            </h1>
            <p className="mt-1 text-sm text-muted-foreground">
              登录以访问用户、角色、权限与资源管理
            </p>
          </div>
        </div>

        <Suspense>
          <LoginForm />
        </Suspense>

        <TestAccountsNote />
      </div>
    </main>
  );
}
