"use client";

import { ThemeProvider } from "next-themes";
import { DashboardShell } from "./dashboard-shell";

export function DashboardThemeWrapper({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <ThemeProvider attribute="data-theme" defaultTheme="dark" enableSystem>
      <DashboardShell>{children}</DashboardShell>
    </ThemeProvider>
  );
}