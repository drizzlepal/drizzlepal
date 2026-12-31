"use client";

import { Wrench } from "lucide-react";
import {
  Drawer,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";
import { Badge } from "@workspace/ui/components/badge";

interface ToolDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

// 工具调用后端尚未实现：此处为占位示意列表，仅用于呈现布局。
const PLACEHOLDER_TOOLS = [
  { name: "网页搜索", description: "联网检索实时信息", kind: "SEARCH" },
  { name: "代码执行", description: "在沙箱中运行代码片段", kind: "CODE" },
  { name: "HTTP 请求", description: "调用外部 HTTP 接口", kind: "HTTP" },
  { name: "知识库检索", description: "从向量知识库召回内容", kind: "RETRIEVAL" },
];

export function ToolDrawer({ open, onOpenChange }: ToolDrawerProps) {
  return (
    <Drawer open={open} onOpenChange={onOpenChange} direction="right">
      <DrawerContent data-testid="tool-drawer" className="w-full sm:max-w-xl">
        <DrawerHeader>
          <DrawerTitle>工具调用</DrawerTitle>
          <DrawerDescription>
            管理智能体可调用的工具（后端接口尚未实现，以下为占位示意）
          </DrawerDescription>
        </DrawerHeader>
        <div className="min-h-0 flex-1 overflow-auto px-5 pb-5">
          <ul className="space-y-2">
            {PLACEHOLDER_TOOLS.map((tool) => (
              <li
                key={tool.kind}
                className="flex items-center justify-between rounded-lg border p-3"
              >
                <div className="flex items-center gap-3">
                  <span className="flex size-8 items-center justify-center rounded-md bg-muted">
                    <Wrench className="size-4 text-muted-foreground" />
                  </span>
                  <div>
                    <p className="text-sm font-medium">{tool.name}</p>
                    <p className="text-sm text-muted-foreground">{tool.description}</p>
                  </div>
                </div>
                <Badge variant="secondary">未实现</Badge>
              </li>
            ))}
          </ul>
        </div>
      </DrawerContent>
    </Drawer>
  );
}
