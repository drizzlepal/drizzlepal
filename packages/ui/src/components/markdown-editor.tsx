"use client";

/* eslint-disable react-hooks/refs */
import { useCallback, useMemo, useRef, useState } from "react";
import { cn } from "../lib/utils";
import { Button } from "./button";
import { ImageUploadDialog } from "./image-upload";
import { Tooltip, TooltipContent, TooltipTrigger } from "./tooltip";
import {
  Bold,
  Italic,
  Strikethrough,
  Code,
  Heading1,
  Heading2,
  Heading3,
  List,
  ListOrdered,
  Quote,
  Link,
  Image,
  Minus,
  Undo,
  Redo,
} from "lucide-react";

export interface MarkdownEditorProps {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  className?: string;
  minHeight?: string;
  onImageUpload?: (file: File) => Promise<string>;
}

export function MarkdownEditor({
  value,
  onChange,
  placeholder = "# 标题\n\n开始编写...",
  className,
  onImageUpload,
}: MarkdownEditorProps) {
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const [showImageDialog, setShowImageDialog] = useState(false);

  const insertText = useCallback(
    (before: string, after: string = "", textPlaceholder: string = "") => {
      const textarea = textareaRef.current;
      if (!textarea) return;

      const start = textarea.selectionStart;
      const end = textarea.selectionEnd;
      const selectedText = value.substring(start, end) || textPlaceholder;
      const newText =
        value.substring(0, start) +
        before +
        selectedText +
        after +
        value.substring(end);

      onChange(newText);

      setTimeout(() => {
        textarea.focus();
        textarea.setSelectionRange(
          start + before.length,
          start + before.length + selectedText.length
        );
      }, 0);
    },
    [value, onChange]
  );

  const handleImageInsert = useCallback(
    (url: string, alt: string) => {
      insertText(`![${alt}](${url})`, "", "");
    },
    [insertText]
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
    [onImageUpload, handleImageInsert]
  );

  const toolbarButtons = useMemo(
    () => [
      {
        icon: <Undo className="size-4" />,
        label: "撤销",
        action: () => {},
      },
      {
        icon: <Redo className="size-4" />,
        label: "重做",
        action: () => {},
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
        label: "代码",
        action: () => insertText("`", "`", "代码"),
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
        icon: <Minus className="size-4" />,
        label: "分割线",
        action: () => insertText("\n---\n", ""),
      },
    ],
    [insertText, onImageUpload]
  );

  const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === "Tab") {
      e.preventDefault();
      const textarea = e.currentTarget;
      const start = textarea.selectionStart;
      const end = textarea.selectionEnd;
      const newValue = value.substring(0, start) + "  " + value.substring(end);
      onChange(newValue);
      setTimeout(() => {
        textarea.selectionStart = textarea.selectionEnd = start + 2;
      }, 0);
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
  };

  return (
    <div
      className={cn(
        "flex flex-col rounded-md border border-input bg-background w-full h-full",
        className
      )}
    >
      <div className="flex flex-wrap items-center gap-0.5 p-1 border-b border-input bg-muted/50">
        {toolbarButtons.map((button, index) => (
          <Tooltip key={index}>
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
      </div>

      <textarea
        ref={textareaRef}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onKeyDown={handleKeyDown}
        onPaste={handlePaste}
        placeholder={placeholder}
        className="flex-1 w-full p-3 bg-transparent border-0 resize-none focus:outline-none focus:ring-0 font-mono text-sm"
        spellCheck={false}
      />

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
