"use client";

import { MarkdownPreview } from "@workspace/ui/components/markdown-preview";

export function BlogMarkdown({ value }: { value: string }) {
  return <MarkdownPreview value={value} />;
}