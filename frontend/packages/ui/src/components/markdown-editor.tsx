"use client";

/* eslint-disable react-hooks/refs */
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { cn } from "../lib/utils";
import { Button } from "./button";
import { MarkdownPreview } from "./markdown-preview";
import { ImageUploadDialog } from "./image-upload";
import { Tooltip, TooltipContent, TooltipTrigger } from "./tooltip";
import {
  Bold,
  Code,
  Eye,
  Heading1,
  Heading2,
  Heading3,
  Image,
  Italic,
  Link,
  List,
  ListOrdered,
  ListTodo,
  Minus,
  Pencil,
  Quote,
  Redo,
  SplitSquareHorizontal,
  SquareCode,
  Strikethrough,
  Table2,
  Undo,
} from "lucide-react";

export interface MarkdownEditorProps {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  className?: string;
  minHeight?: string;
  onImageUpload?: (file: File) => Promise<string>;
}

type ViewMode = "edit" | "split" | "preview";

/** 源码中的顶层块区间（0 起始、 inclusive 行号），与 preview 渲染出的顶层元素一一对应。 */
export interface SourceBlock {
  start: number;
  end: number;
}

const HR_LINE = /^(---|\*\*\*)$/;
const BLOCK_START =
  /^(#{1,6}\s|[-*+]\s|\d+\.\s|>\s?|```|\||---$|\*\*\*$)/;

/** 预览窗格单个顶层元素的几何信息（相对滚动容器的文档位置 + 自身高度）。 */
export interface PreviewChildGeometry {
  height: number;
  relativeTop: number;
}

/** 编辑器首可见行 → 预览锚点（px）；返回 null 表示块映射不可用（调用方退化为比例联动）。 */
export function computePreviewAnchor(
  firstLine: number,
  blocks: SourceBlock[],
  children: PreviewChildGeometry[],
): number | null {
  if (children.length === 0 || children.length !== blocks.length) return null;
  let index = -1;
  for (let i = 0; i < blocks.length; i++) {
    if (firstLine >= (blocks[i] as SourceBlock).start) index = i;
    else break;
  }
  if (index < 0) return 0;
  const block = blocks[index] as SourceBlock;
  const child = children[index] as PreviewChildGeometry;
  const span = Math.max(1, block.end - block.start + 1);
  const progress = Math.min(1, Math.max(0, (firstLine - block.start) / span));
  return Math.max(0, child.relativeTop + progress * child.height);
}

/** 预览滚动位置 → 源码锚点行（小数）；返回 null 同上。 */
export function computeSourceAnchorLine(
  previewScrollTop: number,
  blocks: SourceBlock[],
  children: PreviewChildGeometry[],
): number | null {
  if (children.length === 0 || children.length !== blocks.length) return null;
  for (let i = 0; i < children.length; i++) {
    const child = children[i] as PreviewChildGeometry;
    const bottom = child.relativeTop + child.height;
    if (previewScrollTop < bottom) {
      const block = blocks[i] as SourceBlock;
      const span = Math.max(1, block.end - block.start + 1);
      const progress = Math.min(
        1,
        Math.max(0, (previewScrollTop - child.relativeTop) / Math.max(1, child.height)),
      );
      return block.start + progress * span;
    }
  }
  return (blocks[blocks.length - 1] as SourceBlock).start;
}

/** 按行扫描源码顶层块，扫描口径需与 lib/markdown.ts 的 parseBlock 保持一致。 */
export function scanSourceBlocks(value: string): SourceBlock[] {
  const lines = value.split("\n");
  const blocks: SourceBlock[] = [];
  let i = 0;
  while (i < lines.length) {
    const line = lines[i] ?? "";
    if (!line.trim()) {
      i++;
      continue;
    }
    const start = i;
    if (/^```/.test(line)) {
      i++;
      while (i < lines.length && !/^```/.test(lines[i] ?? "")) i++;
      if (i < lines.length) i++; // 闭合围栏
      blocks.push({ start, end: Math.min(i, lines.length) - 1 });
      continue;
    }
    if (/^#{1,6}\s/.test(line) || HR_LINE.test(line.trim())) {
      blocks.push({ start, end: i });
      i++;
      continue;
    }
    if (/^([-*+]|\d+\.)\s/.test(line)) {
      // 列表块：只把同层列表项并入同一块（与 lib/markdown.ts parseBlock 口径一致）。
      // 缩进嵌套项不作为本块续行，会落入段落扫描（直至空行或下一个块起始）。
      i++;
      while (
        i < lines.length &&
        (lines[i] ?? "").trim() &&
        /^([-*+]|\d+\.)\s/.test(lines[i] ?? "")
      ) {
        i++;
      }
      blocks.push({ start, end: i - 1 });
      continue;
    }
    if (/^>\s?/.test(line)) {
      i++;
      while (i < lines.length && /^>\s?/.test(lines[i] ?? "")) i++;
      blocks.push({ start, end: i - 1 });
      continue;
    }
    if (/^\|/.test(line)) {
      i++;
      while (i < lines.length && /^\|/.test(lines[i] ?? "")) i++;
      blocks.push({ start, end: i - 1 });
      continue;
    }
    // 普通段落：读至空行或下一个块起始
    i++;
    while (
      i < lines.length &&
      (lines[i] ?? "").trim() &&
      !BLOCK_START.test(lines[i] ?? "")
    ) {
      i++;
    }
    blocks.push({ start, end: i - 1 });
  }
  return blocks;
}

/** textarea 实际行高（px），拿不到时退回 20。 */
function readLineHeight(textarea: HTMLTextAreaElement): number {
  const parsed = parseFloat(window.getComputedStyle(textarea).lineHeight);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : 20;
}

interface HistoryEntry {
  value: string;
  sel: [number, number];
}

const VIEW_BUTTONS: { mode: ViewMode; icon: React.ReactNode; label: string }[] = [
  { mode: "edit", icon: <Pencil className="size-4" />, label: "编辑" },
  { mode: "split", icon: <SplitSquareHorizontal className="size-4" />, label: "分屏" },
  { mode: "preview", icon: <Eye className="size-4" />, label: "预览" },
];

export function MarkdownEditor({
  value,
  onChange,
  placeholder = "# 标题\n\n开始编写...",
  className,
  minHeight,
  onImageUpload,
}: MarkdownEditorProps) {
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const [viewMode, setViewMode] = useState<ViewMode>("split");
  const [showImageDialog, setShowImageDialog] = useState(false);

  // ── 分屏滚动联动：以「源码行块 ↔ 预览顶层元素」锚定对齐，所有者锁隔离两窗格回环 ──
  const previewScrollRef = useRef<HTMLDivElement>(null);
  const syncLockRef = useRef<"editor" | "preview" | null>(null);
  const syncLockTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const blockMapRef = useRef<SourceBlock[]>([]);

  useEffect(() => {
    blockMapRef.current = scanSourceBlocks(value);
  }, [value]);

  const claimSyncLock = useCallback((owner: "editor" | "preview") => {
    syncLockRef.current = owner;
    if (syncLockTimerRef.current) clearTimeout(syncLockTimerRef.current);
    syncLockTimerRef.current = setTimeout(() => {
      syncLockRef.current = null;
    }, 120);
  }, []);

  /** 编辑器 → 预览：把首个可见源码行所在的块对齐到预览窗口顶部。 */
  const syncFromEditor = useCallback(() => {
    const textarea = textareaRef.current;
    const preview = previewScrollRef.current;
    if (!textarea || !preview || viewMode !== "split") return;
    if (syncLockRef.current === "preview") return;
    claimSyncLock("editor");

    const lineHeight = readLineHeight(textarea);
    const firstLine = Math.floor(textarea.scrollTop / lineHeight);
    const blocks = blockMapRef.current;
    const root = preview.querySelector<HTMLElement>(".markdown-body");
    const previewRect = preview.getBoundingClientRect();
    const children = root
      ? Array.from(root.children).map((element) => {
          const node = element as HTMLElement;
          return {
            height: node.offsetHeight,
            relativeTop:
              node.getBoundingClientRect().top - previewRect.top + preview.scrollTop,
          };
        })
      : [];
    const anchor = computePreviewAnchor(firstLine, blocks, children);
    if (anchor !== null) {
      preview.scrollTop = anchor;
      return;
    }
    // 块映射不可用（扫描与解析口径漂移）→ 退化为按滚动比例联动
    const maxSource = textarea.scrollHeight - textarea.clientHeight;
    const maxPreview = preview.scrollHeight - preview.clientHeight;
    if (maxSource > 0 && maxPreview > 0) {
      preview.scrollTop = (textarea.scrollTop / maxSource) * maxPreview;
    }
  }, [claimSyncLock, viewMode]);

  /** 预览 → 编辑器：把首个可见的预览块映射回源码行，让 textarea 滚到对应行。 */
  const syncFromPreview = useCallback(() => {
    const textarea = textareaRef.current;
    const preview = previewScrollRef.current;
    if (!textarea || !preview || viewMode !== "split") return;
    if (syncLockRef.current === "editor") return;
    claimSyncLock("preview");

    const blocks = blockMapRef.current;
    const root = preview.querySelector<HTMLElement>(".markdown-body");
    const previewRect = preview.getBoundingClientRect();
    const children = root
      ? Array.from(root.children).map((element) => {
          const node = element as HTMLElement;
          return {
            height: node.offsetHeight,
            relativeTop:
              node.getBoundingClientRect().top - previewRect.top + preview.scrollTop,
          };
        })
      : [];
    const anchorLine = computeSourceAnchorLine(preview.scrollTop, blocks, children);
    if (anchorLine !== null) {
      textarea.scrollTop = anchorLine * readLineHeight(textarea);
      return;
    }
    // 块映射不可用 → 退化为按滚动比例联动
    const maxSource = textarea.scrollHeight - textarea.clientHeight;
    const maxPreview = preview.scrollHeight - preview.clientHeight;
    if (maxPreview > 0 && maxSource > 0) {
      textarea.scrollTop = (preview.scrollTop / maxPreview) * maxSource;
    }
  }, [claimSyncLock, viewMode]);

  const historyRef = useRef<HistoryEntry[]>([{ value, sel: [0, 0] }]);
  const historyIndexRef = useRef(0);
  const lastPushRef = useRef(0);
  const programmaticRef = useRef(false);

  useEffect(() => {
    if (programmaticRef.current) {
      programmaticRef.current = false;
      return;
    }
    historyRef.current = [{ value, sel: [0, 0] }];
    historyIndexRef.current = 0;
  }, [value]);

  const restoreSel = useCallback((sel: [number, number]) => {
    window.setTimeout(() => {
      const textarea = textareaRef.current;
      if (!textarea) return;
      textarea.focus();
      textarea.setSelectionRange(sel[0], sel[1]);
    }, 0);
  }, []);

  const pushHistory = useCallback(
    (sel: [number, number], force: boolean) => {
      const now = Date.now();
      const history = historyRef.current;
      if (!force && now - lastPushRef.current < 600) return;
      lastPushRef.current = now;
      history.length = historyIndexRef.current + 1;
      history.push({ value, sel });
      historyIndexRef.current = history.length - 1;
    },
    [value],
  );

  const commit = useCallback(
    (next: string, restore?: [number, number], forceHistory = false) => {
      if (next === value) return;
      const textarea = textareaRef.current;
      pushHistory(
        textarea ? [textarea.selectionStart, textarea.selectionEnd] : [0, 0],
        forceHistory,
      );
      programmaticRef.current = true;
      onChange(next);
      if (restore) restoreSel(restore);
    },
    [onChange, pushHistory, restoreSel, value],
  );

  const applyHistory = useCallback(
    (direction: -1 | 1) => {
      const history = historyRef.current;
      const index = historyIndexRef.current + direction;
      if (index < 0 || index >= history.length) return;
      historyIndexRef.current = index;
      const entry = history[index];
      if (!entry) return;
      programmaticRef.current = true;
      onChange(entry.value);
      restoreSel(entry.sel);
    },
    [onChange, restoreSel],
  );

  const insertText = useCallback(
    (before: string, after: string = "", textPlaceholder: string = "") => {
      const textarea = textareaRef.current;
      if (!textarea) return;

      const start = textarea.selectionStart;
      const end = textarea.selectionEnd;
      const selectedText = value.substring(start, end) || textPlaceholder;
      const next =
        value.substring(0, start) +
        before +
        selectedText +
        after +
        value.substring(end);

      commit(
        next,
        [start + before.length, start + before.length + selectedText.length],
        true,
      );
    },
    [commit, value],
  );

  const insertCodeBlock = useCallback(() => {
    const textarea = textareaRef.current;
    if (!textarea) return;

    const start = textarea.selectionStart;
    const end = textarea.selectionEnd;
    const selected = value.substring(start, end) || "// 在这里输入代码";
    const block = "```language\n" + selected + "\n```";
    const next = value.substring(0, start) + block + value.substring(end);
    commit(next, [start, start + block.length], true);
  }, [commit, value]);

  const insertTable = useCallback(() => {
    const textarea = textareaRef.current;
    if (!textarea) return;

    const start = textarea.selectionStart;
    const table =
      "\n| 列一 | 列二 | 列三 |\n| :--- | :---: | ---: |\n| 示例 | 示例 | 示例 |\n";
    const next = value.substring(0, start) + table + value.substring(start);
    commit(next, [start + 1, start + 1], true);
  }, [commit, value]);

  const handleImageInsert = useCallback(
    (url: string, alt: string) => {
      insertText(`![${alt}](${url})`, "", "");
    },
    [insertText],
  );

  const handlePaste = useCallback(
    async (e: React.ClipboardEvent) => {
      if (!onImageUpload) return;

      const items = e.clipboardData?.items;
      if (!items) return;

      for (const item of items) {
        if (item.type.startsWith("image/")) {
          e.preventDefault();
          const file = item.getAsFile();
          if (!file) continue;

          try {
            const url = await onImageUpload(file);
            handleImageInsert(url, file.name);
          } catch (error) {
            console.error("Failed to upload image:", error);
          }
          break;
        }
      }
    },
    [onImageUpload, handleImageInsert],
  );

  const toolbarButtons = useMemo(
    () => [
      {
        icon: <Undo className="size-4" />,
        label: "撤销",
        action: () => applyHistory(-1),
      },
      {
        icon: <Redo className="size-4" />,
        label: "重做",
        action: () => applyHistory(1),
      },
      {
        icon: <Heading1 className="size-4" />,
        label: "标题1",
        action: () => insertText("# ", "", "标题"),
      },
      {
        icon: <Heading2 className="size-4" />,
        label: "标题2",
        action: () => insertText("## ", "", "标题"),
      },
      {
        icon: <Heading3 className="size-4" />,
        label: "标题3",
        action: () => insertText("### ", "", "标题"),
      },
      {
        icon: <Bold className="size-4" />,
        label: "粗体",
        action: () => insertText("**", "**", "粗体"),
      },
      {
        icon: <Italic className="size-4" />,
        label: "斜体",
        action: () => insertText("*", "*", "斜体"),
      },
      {
        icon: <Strikethrough className="size-4" />,
        label: "删除线",
        action: () => insertText("~~", "~~", "删除线"),
      },
      {
        icon: <Code className="size-4" />,
        label: "行内代码",
        action: () => insertText("`", "`", "代码"),
      },
      {
        icon: <SquareCode className="size-4" />,
        label: "代码块",
        action: insertCodeBlock,
      },
      {
        icon: <List className="size-4" />,
        label: "无序列表",
        action: () => insertText("- ", "", "列表项"),
      },
      {
        icon: <ListOrdered className="size-4" />,
        label: "有序列表",
        action: () => insertText("1. ", "", "列表项"),
      },
      {
        icon: <ListTodo className="size-4" />,
        label: "任务列表",
        action: () => insertText("- [ ] ", "", "任务"),
      },
      {
        icon: <Quote className="size-4" />,
        label: "引用",
        action: () => insertText("> ", "", "引用"),
      },
      {
        icon: <Link className="size-4" />,
        label: "链接",
        action: () => insertText("[", "](url)", "链接文本"),
      },
      {
        icon: <Image className="size-4" />,
        label: "图片",
        action: () => {
          if (onImageUpload) {
            setShowImageDialog(true);
          } else {
            insertText("![", "](image-url)", "图片描述");
          }
        },
      },
      {
        icon: <Table2 className="size-4" />,
        label: "表格",
        action: insertTable,
      },
      {
        icon: <Minus className="size-4" />,
        label: "分割线",
        action: () => insertText("\n---\n", ""),
      },
    ],
    [applyHistory, insertCodeBlock, insertText, insertTable, onImageUpload],
  );

  const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === "Tab") {
      e.preventDefault();
      const textarea = e.currentTarget;
      const start = textarea.selectionStart;
      const end = textarea.selectionEnd;
      const next = value.substring(0, start) + "  " + value.substring(end);
      commit(next, [start + 2, start + 2]);
    }

    if ((e.ctrlKey || e.metaKey) && e.key === "b") {
      e.preventDefault();
      insertText("**", "**", "粗体");
    }

    if ((e.ctrlKey || e.metaKey) && e.key === "i") {
      e.preventDefault();
      insertText("*", "*", "斜体");
    }

    if ((e.ctrlKey || e.metaKey) && e.key === "k") {
      e.preventDefault();
      insertText("[", "](url)", "链接文本");
    }

    if ((e.ctrlKey || e.metaKey) && e.key === "z" && !e.shiftKey) {
      e.preventDefault();
      applyHistory(-1);
    }

    if ((e.ctrlKey || e.metaKey) && (e.key === "y" || (e.key === "z" && e.shiftKey))) {
      e.preventDefault();
      applyHistory(1);
    }
  };

  const wordCount = useMemo(
    () => (value.trim() ? value.trim().split(/\s+/).length : 0),
    [value],
  );

  return (
    <div
      className={cn(
        "ui-editor-surface flex h-full w-full flex-col",
        className,
      )}
      style={minHeight ? { minHeight } : undefined}
    >
      <div className="flex flex-wrap items-center gap-0.5 border-b border-input bg-muted/50 p-1">
        {toolbarButtons.map((button, index) => (
          <Tooltip key={`${button.label}-${index}`}>
            <TooltipTrigger asChild>
              <Button
                type="button"
                variant="ghost"
                size="sm"
                className="h-(--control-h-sm) w-(--control-h-sm) p-0"
                onClick={button.action}
              >
                {button.icon}
              </Button>
            </TooltipTrigger>
            <TooltipContent side="bottom" sideOffset={8}>
              {button.label}
            </TooltipContent>
          </Tooltip>
        ))}
        <div className="ml-auto flex items-center gap-0.5">
          {VIEW_BUTTONS.map((button) => (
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
      </div>

      <div className="flex min-h-0 flex-1">
        {viewMode !== "preview" && (
          <textarea
            ref={textareaRef}
            value={value}
            onChange={(e) => commit(e.target.value)}
            onKeyDown={handleKeyDown}
            onPaste={handlePaste}
            onScroll={syncFromEditor}
            placeholder={placeholder}
            spellCheck={false}
            className={cn(
              "w-full resize-none border-0 bg-transparent p-3 font-mono text-sm focus:outline-none focus:ring-0",
              viewMode === "split" && "w-1/2 border-r border-input",
            )}
          />
        )}
        {viewMode !== "edit" && (
          <div
            ref={previewScrollRef}
            onScroll={syncFromPreview}
            className="flex-1 overflow-auto p-3"
          >
            <MarkdownPreview value={value} />
          </div>
        )}
      </div>

      <div className="flex shrink-0 items-center justify-between border-t border-input px-3 py-1.5 text-xs text-muted-foreground">
        <span>
          {value.length} 字符 · {wordCount} 词
        </span>
        <span className="uppercase tracking-[0.06em]">Markdown</span>
      </div>

      {onImageUpload && (
        <ImageUploadDialog
          open={showImageDialog}
          onOpenChange={setShowImageDialog}
          onUpload={onImageUpload}
          onInsert={handleImageInsert}
        />
      )}
    </div>
  );
}
