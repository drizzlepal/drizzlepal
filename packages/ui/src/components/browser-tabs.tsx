"use client";

import { cn } from "@workspace/ui/lib/utils";
import type { LucideIcon } from "lucide-react";

interface BrowserTab {
  id: string;
  label: string;
  icon: LucideIcon;
}

interface BrowserTabsProps {
  tabs: BrowserTab[];
  activeTab: string;
  onTabChange: (tabId: string) => void;
}

export function BrowserTabs({
  tabs,
  activeTab,
  onTabChange,
}: BrowserTabsProps) {
  return (
    <div className="flex items-end gap-1">
      {tabs.map((tab) => {
        const Icon = tab.icon;
        const isActive = activeTab === tab.id;

        return (
          <button
            key={tab.id}
            onClick={() => onTabChange(tab.id)}
            className={cn(
              "flex items-center gap-2 px-4 py-2 rounded-t-lg text-sm font-medium transition-all duration-200",
              "border border-b-0",
              isActive
                ? "bg-background text-foreground border-border -mb-px relative"
                : "bg-muted/50 text-muted-foreground hover:bg-muted hover:text-foreground border-transparent",
            )}
          >
            <Icon className="w-4 h-4" />
            {tab.label}
            {isActive && (
              <div className="absolute -bottom-px left-0 right-0 h-px bg-background" />
            )}
          </button>
        );
      })}
    </div>
  );
}
