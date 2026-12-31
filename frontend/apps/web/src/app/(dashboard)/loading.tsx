export default function DashboardLoading() {
  return (
    <div className="flex h-full items-center justify-center bg-background" aria-hidden>
      <div className="size-6 animate-spin rounded-full border-2 border-border border-t-foreground/60" />
    </div>
  );
}
