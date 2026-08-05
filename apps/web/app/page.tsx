export default function HomePage() {
  return (
    <main className="flex min-h-screen items-center justify-center px-6 py-16">
      <div className="w-full max-w-3xl rounded-3xl border border-border bg-card p-10 shadow-sm">
        <div className="space-y-4">
          <p className="text-sm font-medium uppercase tracking-[0.2em] text-muted-foreground">
            Drizzlepal Rebuild
          </p>
          <h1 className="text-4xl font-semibold tracking-tight">Web App has been reset</h1>
          <p className="max-w-2xl text-base leading-7 text-muted-foreground">
            Existing pages and business components have been cleared so the application can be rebuilt from scratch.
            Start here with the new information architecture, routing, and page composition.
          </p>
        </div>
      </div>
    </main>
  );
}
