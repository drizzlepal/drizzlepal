"use client";

import { ResizableContainer } from "@workspace/ui/components/resizable-container";

import { ThemeControls } from "./theme-controls";
import { ComponentShowcase } from "./component-showcase";

export function AppearancePageClient() {
  return (
    <div className="flex h-full min-h-0 gap-0">
      <ResizableContainer direction="horizontal" defaultSize={30} minSize={30} className="shrink-0">
        <aside className="flex h-full min-h-0 flex-col border-r border-border/50 p-5">
          <div className="mb-5 shrink-0">
            <h1 className="text-sm font-semibold tracking-tight">外观设置</h1>
            <p className="mt-1 text-xs text-muted-foreground">
              调整主题参数，实时预览组件效果
            </p>
          </div>
          <div className="min-h-0 flex-1 overflow-y-auto pr-1">
            <ThemeControls />
          </div>
        </aside>
      </ResizableContainer>

      <main className="flex min-h-0 flex-1 flex-col overflow-auto p-5">
        <div className="mb-4">
          <h2 className="text-sm font-semibold tracking-tight">组件预览</h2>
          <p className="mt-0.5 text-xs text-muted-foreground">
            选择组件分类查看样式样例，调整左侧控件观察实时变化
          </p>
        </div>
        <ComponentShowcase />
      </main>
    </div>
  );
}
