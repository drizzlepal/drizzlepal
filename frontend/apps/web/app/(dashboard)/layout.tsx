"use client";

import { DashboardThemeWrapper } from "./dashboard-theme-wrapper";

export default function DashboardLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return <DashboardThemeWrapper>{children}</DashboardThemeWrapper>;
}
