"use client";

/* eslint-disable react-hooks/refs */
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { cn } from "../lib/utils";
import { Button } from "./button";
import { HtmlPreview } from "./html-preview";
import { ImageUploadDialog } from "./image-upload";
import { Tooltip, TooltipContent, TooltipTrigger } from "./tooltip";
import {
  Bold,
  Code,
  Eraser,
  Eye,
  Heading1,
  Heading2,
  Heading3,
  Image,
  Italic,
  Link,
  List,
  ListOrdered,
  Minus,
  Pencil,
  Quote,
  Redo,
  Strikethrough,
  Table2,
  Underline,
  Undo,
} from "lucide-react";

export interface RichTextEditorProps {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  className?: string;
  minHeight?: string;
  onImageUpload?: (file: File) => Promise<string>;
  defaultViewMode?: ViewMode;
}

type ViewMode = "edit" | "source" | "preview";

const VIEW_BUTTONS: { mode: ViewMode; icon: React.ReactNode; label: string }[] = [
  { mode: "edit", icon: <Pencil className="size-4" />, label: "编辑" },
  { mode: "source", icon: <Code className="size-4" />, label: "源码" },
  { mode: "preview", icon: <Eye className="size-4" />, label: "预览" },
];

const TABLE_HTML = `<table border="1" cellspacing="0" cellpadding="6" style="border-collapse:collapse;width:100%"><tbody><tr><th>列一</th><th>列二</th></tr><tr><td>示例</td><td>示例</td></tr></tbody></table>`;

function escapeAttr(value: string): string {
  return value.replace(/&/g, "&amp;").replace(/"/g, "&quot;").replace(/</g, "&lt;");
}

export function RichTextEditor({
  value,
  onChange,
  placeholder = "开始编辑…",
  className,
  minHeight,
  onImageUpload,
  defaultViewMode = "edit",
}: RichTextEditorProps) {
  const editorRef = useRef<HTMLDivElement>(null);
  const [viewMode, setViewMode] = useState<ViewMode>(defaultViewMode);
  const [showImageDialog, setShowImageDialog] = useState(false);

  useEffect(() => {
    const el = editorRef.current;
    if (!el) return;
    if (document.activeElement === el) return;
    if (el.innerHTML !== value) el.innerHTML = value;
  }, [value]);

  const sync = useCallback(() => {
    const el = editorRef.current;
    if (el && el.innerHTML !== value) onChange(el.innerHTML);
  }, [onChange, value]);

  const exec = useCallback(
    (command: string, commandValue?: string) => {
      editorRef.current?.focus();
      document.execCommand(command, false, commandValue);
      sync();
    },
    [sync],
  );

  const insertHtml = useCallback(
    (html: string) => exec("insertHTML", html),
    [exec],
  );

  const insertLink = useCallback(() => {
    const url = window.prompt("输入链接地址（URL）", "https://");
    if (url) exec("createLink", url);
  }, [exec]);

  const handleImageInsert = useCallback(
    (url: string, alt: string) => {
      insertHtml(`<img src="${escapeAttr(url)}" alt="${escapeAttr(alt)}" style="max-width:100%;height:auto" />`);
    },
    [insertHtml],
  );

  const insertImage = useCallback(() => {
    if (onImageUpload) {
      setShowImageDialog(true);
      return;
    }
    const url = window.prompt("输入图片地址（URL）", "https://");
    if (url) handleImageInsert(url, "图片");
  }, [onImageUpload, handleImageInsert]);

  const handleInput = useCallback(() => {
    sync();
  }, [sync]);

  const handleKeyDown = useCallback(
    (e: React.KeyboardEvent<HTMLDivElement>) => {
      if (e.ctrlKey || e.metaKey) {
        const key = e.key.toLowerCase();
        if (key === "b") {
          e.preventDefault();
          exec("bold");
        } else if (key === "i") {
          e.preventDefault();
          exec("italic");
        } else if (key === "u") {
          e.preventDefault();
          exec("underline");
        }
      }
    },
    [exec],
  );

  const toolbarButtons = useMemo(
    () => [
      { icon: <Undo className="size-4" />, label: "撤销", action: () => exec("undo") },
      { icon: <Redo className="size-4" />, label: "重做", action: () => exec("redo") },
      { icon: <Heading1 className="size-4" />, label: "标题1", action: () => exec("formatBlock", "h1") },
      { icon: <Heading2 className="size-4" />, label: "标题2", action: () => exec("formatBlock", "h2") },
      { icon: <Heading3 className="size-4" />, label: "标题3", action: () => exec("formatBlock", "h3") },
      { icon: <Bold className="size-4" />, label: "粗体", action: () => exec("bold") },
      { icon: <Italic className="size-4" />, label: "斜体", action: () => exec("italic") },
      { icon: <Underline className="size-4" />, label: "下划线", action: () => exec("underline") },
      { icon: <Strikethrough className="size-4" />, label: "删除线", action: () => exec("strikeThrough") },
      { icon: <List className="size-4" />, label: "无序列表", action: () => exec("insertUnorderedList") },
      { icon: <ListOrdered className="size-4" />, label: "有序列表", action: () => exec("insertOrderedList") },
      { icon: <Quote className="size-4" />, label: "引用", action: () => exec("formatBlock", "blockquote") },
      { icon: <Link className="size-4" />, label: "链接", action: insertLink },
      { icon: <Image className="size-4" />, label: "图片", action: insertImage },
      { icon: <Table2 className="size-4" />, label: "表格", action: () => insertHtml(TABLE_HTML) },
      { icon: <Minus className="size-4" />, label: "分割线", action: () => insertHtml("<hr />") },
      { icon: <Eraser className="size-4" />, label: "清除格式", action: () => exec("removeFormat") },
    ],
    [exec, insertHtml, insertLink, insertImage],
  );

  const wordCount = useMemo(() => {
    const text = value.replace(/<[^>]*>/g, "").replace(/&nbsp;/g, " ");
    return text.trim() ? text.trim().split(/\s+/).length : 0;
  }, [value]);

  return (
    <div
      className={cn(
        "flex h-full w-full flex-col rounded-md border border-input bg-background",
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
                onMouseDown={(e) => e.preventDefault()}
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
        {viewMode === "edit" && (
          <div
            ref={editorRef}
            contentEditable
            suppressContentEditableWarning
            role="textbox"
            aria-multiline="true"
            aria-label="富文本编辑器"
            data-placeholder={placeholder}
            className="rich-text-editor min-h-0 w-full flex-1 overflow-auto px-3 py-3 text-sm leading-7 focus:outline-none focus:ring-0"
            onInput={handleInput}
            onKeyDown={handleKeyDown}
          />
        )}
        {viewMode === "source" && (
          <textarea
            value={value}
            onChange={(e) => onChange(e.target.value)}
            placeholder={placeholder}
            spellCheck={false}
            className="w-full resize-none border-0 bg-transparent p-3 font-mono text-sm focus:outline-none focus:ring-0"
          />
        )}
        {viewMode === "preview" && (
          <div className="w-full flex-1 overflow-auto">
            <HtmlPreview value={value} className="h-full w-full rounded-none border-0" />
          </div>
        )}
      </div>

      <div className="flex shrink-0 items-center justify-between border-t border-input px-3 py-1.5 text-xs text-muted-foreground">
        <span>
          {value.length} 字符 · {wordCount} 词
        </span>
        <span className="uppercase tracking-[0.06em]">HTML</span>
      </div>

      <style>{`
        .rich-text-editor:empty::before {
          content: attr(data-placeholder);
          color: var(--muted-foreground);
          pointer-events: none;
        }
        .rich-text-editor h1 { font-size: 1.5em; font-weight: 700; margin: 0.6em 0; }
        .rich-text-editor h2 { font-size: 1.3em; font-weight: 700; margin: 0.6em 0; }
        .rich-text-editor h3 { font-size: 1.15em; font-weight: 600; margin: 0.6em 0; }
        .rich-text-editor ul { list-style: disc; padding-left: 1.5em; }
        .rich-text-editor ol { list-style: decimal; padding-left: 1.5em; }
        .rich-text-editor blockquote {
          margin: 0.5em 0; padding: 0.125rem 0 0.125rem 1em;
          border-left: 0.25em solid var(--border); color: var(--muted-foreground);
        }
        .rich-text-editor pre {
          margin: 0.5em 0; padding: 0.875rem; overflow: auto; border-radius: 0.5rem;
          background-color: var(--muted); font-family: var(--font-mono), ui-monospace, monospace;
        }
        .rich-text-editor table { border-collapse: collapse; width: 100%; margin: 0.5em 0; }
        .rich-text-editor a { color: var(--primary); }
        .rich-text-editor img { max-width: 100%; height: auto; }
        .rich-text-editor hr { border: 0; height: 0.125rem; background-color: var(--border); margin: 1em 0; }
      `}</style>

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
