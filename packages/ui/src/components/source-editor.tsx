"use client";

import { useMemo, useState } from "react";
import { cn } from "../lib/utils";
import { Button } from "./button";
import { HtmlPreview } from "./html-preview";
import { Tooltip, TooltipContent, TooltipTrigger } from "./tooltip";
import { Eye, Pencil } from "lucide-react";

export interface SourceEditorProps {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  preview?: "plain" | "html";
  className?: string;
  minHeight?: string;
  defaultViewMode?: "edit" | "preview";
}

/**
 * Mono source editor with an edit / preview toggle.
 * - `preview="plain"` renders the value as pre-formatted text.
 * - `preview="html"` renders the value inside a sandboxed iframe.
 */
export function SourceEditor({
  value,
  onChange,
  placeholder = "输入内容…",
  preview = "plain",
  className,
  minHeight,
  defaultViewMode = "edit",
}: SourceEditorProps) {
  const [viewMode, setViewMode] = useState<"edit" | "preview">(defaultViewMode);

  const wordCount = useMemo(
    () => (value.trim() ? value.trim().split(/\s+/).length : 0),
    [value],
  );

  return (
    <div
      className={cn(
        "flex h-full w-full flex-col rounded-md border border-input bg-background",
        className,
      )}
      style={minHeight ? { minHeight } : undefined}
    >
      <div className="flex items-center justify-end gap-0.5 border-b border-input bg-muted/50 p-1">
        {(
          [
            { mode: "edit", icon: <Pencil className="size-4" />, label: "编辑" },
            { mode: "preview", icon: <Eye className="size-4" />, label: "预览" },
          ] as const
        ).map((button) => (
          <Tooltip key={button.mode}>
            <TooltipTrigger asChild>
              <Button
                type="button"
                variant={viewMode === button.mode ? "secondary" : "ghost"}
                size="sm"
                className="h-(--control-h-sm) w-(--control-h-sm) p-0"
                onClick={() => setViewMode(button.mode)}
              >
                {button.icon}
              </Button>
            </TooltipTrigger>
            <TooltipContent side="bottom" sideOffset={8}>
              {button.label}
            </TooltipContent>
          </Tooltip>
        ))}
      </div>

      {viewMode === "edit" ? (
        <textarea
          value={value}
          onChange={(e) => onChange(e.target.value)}
          placeholder={placeholder}
          spellCheck={false}
          className="min-h-0 w-full flex-1 resize-none border-0 bg-transparent p-3 font-mono text-sm focus:outline-none focus:ring-0"
        />
      ) : preview === "html" ? (
        <div className="min-h-0 w-full flex-1 overflow-auto">
          <HtmlPreview value={value} className="h-full w-full rounded-none border-0" />
        </div>
      ) : (
        <pre className="min-h-0 w-full flex-1 overflow-auto whitespace-pre-wrap break-words border-0 bg-transparent p-3 font-mono text-sm">
          {value || placeholder}
        </pre>
      )}

      <div className="flex shrink-0 items-center justify-between border-t border-input px-3 py-1.5 text-xs text-muted-foreground">
        <span>
          {value.length} 字符 · {wordCount} 词
        </span>
        <span className="uppercase tracking-[0.06em]">
          {preview === "html" ? "HTML" : "纯文本"}
        </span>
      </div>
    </div>
  );
}
