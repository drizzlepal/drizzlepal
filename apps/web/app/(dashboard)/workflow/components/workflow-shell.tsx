"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { History, Workflow } from "lucide-react";
import { SidebarNav, type NavItem } from "@workspace/ui/components/SidebarNav";

const WORKFLOW_NAV_ITEMS: NavItem[] = [
  { key: "definitions", label: "流程定义", icon: Workflow, href: "/workflow" },
  { key: "instances", label: "运行记录", icon: History, href: "/workflow/instances" },
];

export function WorkflowShell({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();

  // 取最长匹配，避免 /workflow/instances 被短的 /workflow 抢走选中态
  const selectedKey =
    [...WORKFLOW_NAV_ITEMS]
      .sort((a, b) => (b.href?.length ?? 0) - (a.href?.length ?? 0))
      .find(
        (item) =>
          item.href && (pathname === item.href || pathname.startsWith(`${item.href}/`)),
      )?.key ?? "definitions";

  return (
    <SidebarNav
      items={WORKFLOW_NAV_ITEMS}
      selectedKey={selectedKey}
      onSelect={(item) => item.href && router.push(item.href)}
      brand={(collapsed) =>
        collapsed ? (
          <Workflow className="size-4 shrink-0 text-primary" />
        ) : (
          <div className="flex min-w-0 items-center gap-2 text-sm font-medium tracking-[-0.01em]">
            <Workflow className="size-4 shrink-0 text-primary" />
            <span className="truncate">工作流中心</span>
          </div>
        )
      }
    >
      <main className="h-full overflow-auto">{children}</main>
    </SidebarNav>
  );
}
