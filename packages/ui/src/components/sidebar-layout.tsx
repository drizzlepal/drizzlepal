"use client";

import {
  createContext,
  useContext,
  useState,
  useMemo,
  type ReactNode,
} from "react";
import { ResizableSidebar } from "@workspace/ui/components/resizable-sidebar";

type SidebarContextType = {
  setSidebarContent: (content: ReactNode) => void;
};

const SidebarContext = createContext<SidebarContextType>({
  setSidebarContent: () => {},
});

export function useSidebarContent() {
  return useContext(SidebarContext);
}

interface SidebarLayoutProps {
  children: ReactNode;
}

const SIDEBAR_MIN = 300;
const SIDEBAR_MAX = 440;

export function SidebarLayout({ children }: SidebarLayoutProps) {
  const [sidebarWidth, setSidebarWidth] = useState(() => {
    if (typeof window === "undefined") return SIDEBAR_MIN;
    return Number(localStorage.getItem("sidebar_width")) || SIDEBAR_MIN;
  });
  const [collapsed, setCollapsed] = useState(() => {
    if (typeof window === "undefined") return false;
    return localStorage.getItem("sidebar_collapsed") === "true";
  });
  const [sidebarContent, setSidebarContent] = useState<ReactNode>(null);

  const hasSidebar = sidebarContent !== null;

  const className = useMemo(
    () => `app${!hasSidebar ? " app-permission" : ""}`,
    [hasSidebar],
  );

  return (
    <SidebarContext.Provider value={{ setSidebarContent }}>
      <div className={className}>
        {hasSidebar && (
          <ResizableSidebar
            width={sidebarWidth}
            collapsed={collapsed}
            onWidthChange={(w, c) => {
              setSidebarWidth(w);
              setCollapsed(c);
              localStorage.setItem("sidebar_width", String(w));
              localStorage.setItem("sidebar_collapsed", String(c));
            }}
          >
            {sidebarContent}
          </ResizableSidebar>
        )}
        <div className="center-panel" id="centerPanel">
          {children}
        </div>
      </div>
    </SidebarContext.Provider>
  );
}
