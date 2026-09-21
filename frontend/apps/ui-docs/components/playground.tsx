"use client";

import * as React from "react";
import { Check, Copy, Pencil, PencilOff } from "lucide-react";
import { LiveEditor, LiveError, LivePreview, LiveProvider } from "react-live";
import { cn } from "@workspace/ui/lib/utils";
import { playgroundScope } from "@/lib/playground-scope";

interface PlaygroundProps {
  code: string;
  title?: string;
  description?: string;
  height?: string | number;
  noInline?: boolean;
  className?: string;
}

export function Playground({
  code,
  title,
  description,
  height,
  noInline = false,
  className,
}: PlaygroundProps) {
  const [editing, setEditing] = React.useState(false);
  const [copied, setCopied] = React.useState(false);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(code);
      setCopied(true);
      setTimeout(() => setCopied(false), 1600);
    } catch {
      setCopied(false);
    }
  };

  return (
    <div
      className={cn(
        "overflow-hidden rounded-xl border border-border bg-background shadow-sm",
        className
      )}
    >
      <div className="flex items-center justify-between border-b border-border px-4 py-2">
        <span className="text-xs font-medium text-muted-foreground">
          {editing ? "代码编辑 · 实时预览" : "实时预览"}
        </span>
        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={() => setEditing((v) => !v)}
            className={cn(
              "inline-flex items-center gap-1.5 rounded-md px-2 py-1 text-xs font-medium transition-colors",
              editing
                ? "bg-muted text-foreground"
                : "text-muted-foreground hover:text-foreground"
            )}
            aria-pressed={editing}
          >
            {editing ? <PencilOff className="size-3.5" /> : <Pencil className="size-3.5" />}
            编辑
          </button>
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center gap-1 rounded-md px-2 py-1 text-xs text-muted-foreground transition-colors hover:text-foreground"
            aria-label="复制代码"
          >
            {copied ? <Check className="size-3.5" /> : <Copy className="size-3.5" />}
            {copied ? "已复制" : "复制"}
          </button>
        </div>
      </div>

      <LiveProvider code={code} scope={playgroundScope} noInline={noInline}>
        <div className={cn("grid", editing && "md:grid-cols-2")}>
          {editing ? (
            <div className="border-b border-border md:border-b-0 md:border-r md:border-border">
              <LiveEditor
                className="overflow-x-auto font-mono text-[12.5px] leading-relaxed outline-none"
                style={{
                  minHeight: height ?? 320,
                  padding: 12,
                  background: "var(--bg)",
                  color: "var(--text)",
                }}
              />
            </div>
          ) : null}
          <div
            className="flex flex-col gap-4 p-6"
            style={{ minHeight: height ?? 320 }}
          >
            <div className="flex flex-wrap items-center gap-4">
              <LivePreview className="w-full" />
            </div>
            <LiveError className="w-full rounded-md bg-destructive/10 px-3 py-2 text-xs text-destructive" />
          </div>
        </div>
      </LiveProvider>

      {title || description ? (
        <div className="border-t border-border px-4 py-3">
          {title ? (
            <div className="text-sm font-semibold text-foreground">{title}</div>
          ) : null}
          {description ? (
            <div className="mt-0.5 text-xs text-muted-foreground">{description}</div>
          ) : null}
        </div>
      ) : null}
    </div>
  );
}
