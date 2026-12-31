"use client";

import * as React from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { AlertCircle } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { useAuth } from "@/components/auth-context";
import { getErrorMessage } from "@workspace/commons/errors";

export function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { login } = useAuth();
  const [identifier, setIdentifier] = React.useState("");
  const [password, setPassword] = React.useState("");
  const [error, setError] = React.useState<string | null>(null);
  const [loading, setLoading] = React.useState(false);

  const expiredNotice = React.useMemo(
    () => searchParams.get("reason") === "expired",
    [searchParams],
  );

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!identifier.trim() || !password) {
      setError("请输入用户名/用户编码和密码");
      return;
    }
    setLoading(true);
    setError(null);
    try {
      await login(identifier.trim(), password);
      router.replace("/");
    } catch (err) {
      setError(getErrorMessage(err, "用户名或密码错误"));
    } finally {
      setLoading(false);
    }
  };

  return (
    <form className="space-y-4" onSubmit={handleSubmit}>
      {expiredNotice && (
        <div className="flex items-start gap-2 rounded-md border border-amber-600/35 bg-amber-600/12 px-3 py-2.5 text-sm text-amber-700 dark:border-amber-400/35 dark:bg-amber-400/12 dark:text-amber-400">
          <AlertCircle className="mt-0.5 size-4 shrink-0" />
          <span>登录已过期，请重新登录后再试。</span>
        </div>
      )}
      <div className="space-y-2">
        <label className="text-sm font-medium" htmlFor="username">
          用户名 / 用户编码
        </label>
        <Input
          id="username"
          placeholder="用户名或用户编码"
          autoComplete="username"
          value={identifier}
          onChange={(event) => setIdentifier(event.target.value)}
        />
      </div>
      <div className="space-y-2">
        <label className="text-sm font-medium" htmlFor="password">
          密码
        </label>
        <Input
          id="password"
          type="password-visible"
          placeholder="密码"
          autoComplete="current-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
      </div>

      {error && (
        <p className="text-sm text-destructive" role="alert">
          {error}
        </p>
      )}

      <Button className="w-full" type="submit" disabled={loading}>
        {loading ? "登录中..." : "登录"}
      </Button>
    </form>
  );
}
