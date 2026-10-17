"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import {
  BookOpen,
  FileText,
  FolderKanban,
  GraduationCap,
  LayoutTemplate,
} from "lucide-react";
import { SidebarNav, type NavItem } from "@workspace/ui/components/SidebarNav";

const RESUMES_NAV_ITEMS: NavItem[] = [
  { key: "resumes", label: "我的简历", icon: FileText, href: "/resumes" },
  { key: "skills", label: "技能管理", icon: GraduationCap, href: "/resumes/skills" },
  { key: "knowledge", label: "知识库", icon: BookOpen, href: "/resumes/knowledge" },
  { key: "projects", label: "项目经验", icon: FolderKanban, href: "/resumes/projects" },
  { key: "templates", label: "简历模板", icon: LayoutTemplate, href: "/resumes/templates" },
];

export function ResumesShell({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();

  // 取最长匹配，避免 /resumes/skills 被短的 /resumes 抢走选中态
  const selectedKey =
    [...RESUMES_NAV_ITEMS]
      .sort((a, b) => (b.href?.length ?? 0) - (a.href?.length ?? 0))
      .find(
        (item) =>
          item.href && (pathname === item.href || pathname.startsWith(`${item.href}/`)),
      )?.key ?? "resumes";

  return (
    <SidebarNav
      items={RESUMES_NAV_ITEMS}
      selectedKey={selectedKey}
      onSelect={(item) => item.href && router.push(item.href)}
      brand={(collapsed) =>
        collapsed ? (
          <FileText className="size-4 shrink-0 text-primary" />
        ) : (
          <div className="flex min-w-0 items-center gap-2 text-sm font-medium tracking-[-0.01em]">
            <FileText className="size-4 shrink-0 text-primary" />
            <span className="truncate">简历中心</span>
          </div>
        )
      }
    >
      <main className="h-full overflow-auto">{children}</main>
    </SidebarNav>
  );
}
