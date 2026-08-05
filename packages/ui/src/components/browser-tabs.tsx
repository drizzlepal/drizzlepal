"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { animateIfAllowed, stopAnimation } from "@workspace/ui/lib/motion";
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
  const tabRefs = React.useRef<Record<string, HTMLButtonElement | null>>({});

  React.useEffect(() => {
    const target = tabRefs.current[activeTab];
    const animation = animateIfAllowed(target, {
      scale: [0.96, 1.04, 1],
      translateY: [2, 0],
      duration: 420,
      ease: "out(4)",
    });

    return () => stopAnimation(animation);
  }, [activeTab]);

  return (
    <div className="flex items-end gap-1">
      {tabs.map((tab) => {
        const Icon = tab.icon;
        const isActive = activeTab === tab.id;

        return (
          <button
            key={tab.id}
            ref={(node) => {
              tabRefs.current[tab.id] = node;
            }}
            onClick={() => {
              animateIfAllowed(tabRefs.current[tab.id], {
                scale: [1, 0.96, 1.02, 1],
                duration: 280,
                ease: "out(3)",
              });
              onTabChange(tab.id);
            }}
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
