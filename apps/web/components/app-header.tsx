"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { ThemeToggle } from "@/components/theme-toggle";

const navItems = [
  { href: "/schedules", label: "日程管理" },
  { href: "/tools", label: "工具管理" },
  { href: "/permissions", label: "权限管理" },
  { href: "/ui-components", label: "UI 组件" },
];

export function AppHeader() {
  const pathname = usePathname();

  const isActive = (href: string) => {
    if (href === "/schedules") return pathname.startsWith("/schedules");
    if (href === "/tools") return pathname.startsWith("/tools");
    if (href === "/permissions/users") return pathname.startsWith("/permissions");
    if (href === "/ui-components") return pathname.startsWith("/ui-components");
    return pathname === href;
  };

  return (
    <header className="app-header" id="appHeader">
      <div className="app-header-left">
        <Link href="/" className="app-header-logo">
          <svg viewBox="0 0 28 28" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
            <path d="M14 3C12 3 7 10 7 16a7 7 0 0 0 14 0c0-6-5-13-7-13z"/>
            <path d="M12 16c0 2 1 3 2 3" strokeWidth="1.5"/>
            <path d="M14 8v2" strokeWidth="1.5" opacity="0.6"/>
            <path d="M11 10l1 1" strokeWidth="1.2" opacity="0.4"/>
            <path d="M17 10l-1 1" strokeWidth="1.2" opacity="0.4"/>
          </svg>
          <span>Drizzlepal</span>
        </Link>
      </div>
      <div className="app-header-middle">
        <div className="page-nav-wrap">
          {navItems.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className={`page-nav-btn${isActive(item.href) ? " active" : ""}`}
            >
              {item.label}
              <span className="nav-indicator" />
            </Link>
          ))}
        </div>
        <ThemeToggle />
      </div>
    </header>
  );
}
