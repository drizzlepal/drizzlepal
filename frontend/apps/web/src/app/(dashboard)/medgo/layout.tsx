"use client";

import * as React from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";

const MEDGO_NAV_ITEMS = [
  { key: "departments", label: "科室管理", href: "/medgo/departments" },
  { key: "doctors", label: "医生管理", href: "/medgo/doctors" },
  { key: "shifts", label: "号源排班", href: "/medgo/shifts" },
  { key: "registrations", label: "挂号记录", href: "/medgo/registrations" },
];

export default function MedgoLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  return (
    <div className="flex h-full flex-col">
      <nav className="flex shrink-0 items-center gap-1 border-b px-6 py-3">
        {MEDGO_NAV_ITEMS.map((item) => {
          const active = pathname === item.href || pathname.startsWith(`${item.href}/`);
          return (
            <Link
              key={item.key}
              href={item.href}
              className={`rounded-md px-3 py-1.5 text-sm transition-colors ${
                active
                  ? "bg-primary text-primary-foreground"
                  : "text-muted-foreground hover:bg-muted hover:text-foreground"
              }`}
            >
              {item.label}
            </Link>
          );
        })}
      </nav>
      <main className="min-h-0 flex-1 overflow-auto p-6">{children}</main>
    </div>
  );
}
