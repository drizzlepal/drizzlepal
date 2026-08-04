"use client";

import type { ReactNode } from "react";
import {
  SidebarLayout,
  useSidebarContent,
} from "@workspace/ui/components/sidebar-layout";

export { useSidebarContent };

export default function DashboardLayout({ children }: { children: ReactNode }) {
  return <SidebarLayout>{children}</SidebarLayout>;
}
