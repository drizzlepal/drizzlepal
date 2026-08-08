"use client";

import { useMemo } from "react";
import { cn } from "../lib/utils";
import { parseMarkdown } from "../lib/markdown";

export interface MarkdownPreviewProps {
  value: string;
  className?: string;
  theme?: "light" | "dark";
}

const baseStyles = `
  .markdown-body {
    font-size: 0.875rem;
    line-height: 1.6;
    color: #24292e;
  }
  .markdown-body h1 { font-size: 2em; font-weight: 600; margin: 0.67em 0; border-bottom: 0.0625rem solid #eaecef; padding-bottom: 0.3em; }
  .markdown-body h2 { font-size: 1.5em; font-weight: 600; margin: 1em 0 0.5em; border-bottom: 0.0625rem solid #eaecef; padding-bottom: 0.3em; }
  .markdown-body h3 { font-size: 1.25em; font-weight: 600; margin: 1em 0 0.5em; }
  .markdown-body h4 { font-size: 1em; font-weight: 600; margin: 1em 0 0.5em; }
  .markdown-body h5 { font-size: 0.875em; font-weight: 600; margin: 1em 0 0.5em; }
  .markdown-body h6 { font-size: 0.85em; font-weight: 600; margin: 1em 0 0.5em; color: #6a737d; }
  .markdown-body p { margin: 0 0 1rem; }
  .markdown-body a { color: #0366d6; text-decoration: none; }
  .markdown-body a:hover { text-decoration: underline; }
  .markdown-body strong { font-weight: 600; }
  .markdown-body em { font-style: italic; }
  .markdown-body del { text-decoration: line-through; }
  .markdown-body code { padding: 0.2em 0.4em; margin: 0; font-size: 85%; background-color: rgba(27,31,35,0.05); border-radius: 0.1875rem; font-family: monospace; }
  .markdown-body pre { padding: 1rem; overflow: auto; font-size: 85%; line-height: 1.45; background-color: #f6f8fa; border-radius: 0.1875rem; margin: 0 0 1rem; }
  .markdown-body pre code { padding: 0; margin: 0; background-color: transparent; border-radius: 0; font-size: 100%; }
  .markdown-body code.inline { padding: 0.2em 0.4em; margin: 0; font-size: 85%; background-color: rgba(27,31,35,0.05); border-radius: 0.1875rem; }
  .markdown-body ul, .markdown-body ol { padding-left: 2em; margin: 0 0 1rem; }
  .markdown-body li + li { margin-top: 0.25em; }
  .markdown-body blockquote { padding: 0 1em; color: #6a737d; border-left: 0.25em solid #dfe2e5; margin: 0 0 1rem; }
  .markdown-body hr { height: 0.25em; padding: 0; margin: 1.5rem 0; background-color: #e1e4e8; border: 0; }
  .markdown-body table { border-collapse: collapse; width: 100%; margin: 0 0 1rem; }
  .markdown-body table th, .markdown-body table td { padding: 0.375rem 0.8125rem; border: 0.0625rem solid #dfe2e5; }
  .markdown-body table th { font-weight: 600; background-color: #f6f8fa; }
  .markdown-body table tr:nth-child(2n) { background-color: #f6f8fa; }
  .markdown-body img { max-width: 100%; height: auto; }
`;

const darkStyles = `
  .markdown-body.dark {
    color: #c9d1d9;
  }
  .markdown-body.dark h1, .markdown-body.dark h2 { border-bottom-color: #30363d; }
  .markdown-body.dark h6 { color: #8b949e; }
  .markdown-body.dark a { color: #58a6ff; }
  .markdown-body.dark code.inline { background-color: rgba(110,118,129,0.4); }
  .markdown-body.dark pre { background-color: #161b22; }
  .markdown-body.dark blockquote { color: #8b949e; border-left-color: #30363d; }
  .markdown-body.dark hr { background-color: #30363d; }
  .markdown-body.dark table th, .markdown-body.dark table td { border-color: #30363d; }
  .markdown-body.dark table th { background-color: #161b22; }
  .markdown-body.dark table tr:nth-child(2n) { background-color: #161b22; }
`;

export function MarkdownPreview({
  value,
  className,
  theme = "light",
}: MarkdownPreviewProps) {
  const html = useMemo(() => parseMarkdown(value), [value]);

  return (
    <>
      <style dangerouslySetInnerHTML={{ __html: baseStyles + darkStyles }} />
      <div
        className={cn(
          "markdown-body",
          theme === "dark" && "dark",
          className
        )}
        dangerouslySetInnerHTML={{ __html: html }}
      />
    </>
  );
}
