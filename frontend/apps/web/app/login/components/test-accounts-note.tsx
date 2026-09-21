export function TestAccountsNote() {
  const isTestEnv = process.env.APP_ENV === "test";
  const version = process.env.APP_VERSION;

  if (!isTestEnv && !version) return null;

  return (
    <div className="mt-6 rounded-xl border border-border bg-muted/40 p-3 text-center">
      {isTestEnv && (
        <>
          <p className="text-xs font-medium text-muted-foreground">测试账号：</p>
          <p className="mt-1 text-xs text-muted-foreground">
            admin / Admin@123456
          </p>
        </>
      )}
      {version && (
        <p className="text-xs text-muted-foreground">版本 v{version}</p>
      )}
    </div>
  );
}
