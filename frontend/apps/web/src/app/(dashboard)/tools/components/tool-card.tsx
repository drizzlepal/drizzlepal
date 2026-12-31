"use client";

// 单个工具卡片：图标 + 名称 + 描述 + 图标化标签，点击打开抽屉。

import * as React from "react";

import { Card, CardContent } from "@workspace/ui/components/card";
import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import { Wrench } from "lucide-react";

import type { Tool } from "@workspace/domains-tool/domain";

import { BUILTIN_TOOL_ICONS } from "./builtin-tool-icons";

interface ToolCardProps {
  tool: Tool;
  iconUrl?: string;
  onSelect: (tool: Tool) => void;
}

export function ToolCard({ tool, iconUrl, onSelect }: ToolCardProps) {
  // 图标优先级：自定义上传图标（att: 预签名直链）> 内置图标映射 > 默认扳手
  const BuiltinIcon = tool.builtIn ? BUILTIN_TOOL_ICONS[tool.code] : undefined;
  return (
    <Card
      role="button"
      tabIndex={0}
      data-testid="tool-card"
      className={cn(
        "group cursor-pointer gap-2 py-4 transition-shadow hover:shadow-md focus-visible:outline-none",
        !tool.enabled && "pointer-events-none opacity-50",
      )}
      onClick={() => onSelect(tool)}
      onKeyDown={(event) => {
        if (event.key === "Enter" || event.key === " ") {
          event.preventDefault();
          onSelect(tool);
        }
      }}
    >
      <CardContent className="flex items-start gap-3">
        <div className="flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-md border bg-muted/40 text-muted-foreground">
          {iconUrl ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={iconUrl} alt="" className="h-full w-full object-contain" />
          ) : BuiltinIcon ? (
            <BuiltinIcon className="h-5 w-5" />
          ) : (
            <Wrench className="h-5 w-5" />
          )}
        </div>
        <div className="min-w-0 flex-1 space-y-1">
          <div className="flex items-center gap-2">
            <p className="truncate font-medium text-dp-sm">{tool.name}</p>
            {!tool.enabled ? <Badge variant="secondary">已停用</Badge> : null}
          </div>
          <p className="line-clamp-2 text-muted-foreground text-dp-sm/6">
            {tool.description || "暂无描述"}
          </p>
          {tool.tags && tool.tags.length > 0 ? (
            <div className="flex flex-wrap gap-1 pt-0.5">
              {tool.tags.slice(0, 4).map((tag) => (
                <Badge
                  key={tag.id}
                  variant="outline"
                  className="text-[0.6875rem]"
                  style={tag.color ? { borderColor: tag.color, color: tag.color } : undefined}
                >
                  {tag.name}
                </Badge>
              ))}
              {tool.tags.length > 4 ? (
                <Badge variant="outline" className="text-[0.6875rem]">
                  +{tool.tags.length - 4}
                </Badge>
              ) : null}
            </div>
          ) : null}
        </div>
      </CardContent>
    </Card>
  );
}
