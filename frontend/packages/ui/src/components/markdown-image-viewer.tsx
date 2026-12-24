"use client";

import { MarkdownContent } from "./markdown-content";
import { ImageLightbox } from "./image-lightbox";
import { useState } from "react";
import { cn } from "../lib/utils";

export interface MarkdownImageViewerProps {
  value: string;
  theme?: "light" | "dark";
  className?: string;
}

/**
 * 带图片点击全屏预览的 Markdown 内容容器。
 *
 * - 服务端渲染 Markdown HTML（复用 MarkdownContent），保持首屏性能。
 * - 客户端通过事件委托监听容器内图片点击，点击图片后打开全屏灯箱预览。
 * - 再次点击灯箱关闭按钮或遮罩区域即可收起。
 */
export function MarkdownImageViewer({
  value,
  theme,
  className,
}: MarkdownImageViewerProps) {
  const [open, setOpen] = useState(false);
  const [imageSrc, setImageSrc] = useState("");

  const handleClick = (e: React.MouseEvent) => {
    const img = (e.target as Element).closest("img") as HTMLImageElement | null;
    if (!img) return;
    e.preventDefault();
    setImageSrc(img.src);
    setOpen(true);
  };

  return (
    <div
      className={cn("markdown-image-viewer", className)}
      onClick={handleClick}
    >
      <MarkdownContent value={value} theme={theme} />
      {open && (
        <ImageLightbox
          open={open}
          src={imageSrc}
          onOpenChange={setOpen}
        />
      )}
    </div>
  );
}
