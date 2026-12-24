"use client";

import * as React from "react";
import { Dialog as DialogPrimitive } from "radix-ui";
import { XIcon, ZoomInIcon, ZoomOutIcon, RotateCcwIcon } from "lucide-react";

import { cn } from "../lib/utils";
import { animateIfAllowed, stopAnimation } from "../lib/motion";
import { Button } from "./button";

const SCALE_STEP = 0.25;
const MIN_SCALE = 0.5;
const MAX_SCALE = 3;

function ImageLightboxOverlay({
  className,
  ...props
}: React.ComponentProps<typeof DialogPrimitive.Overlay>) {
  const overlayRef = React.useRef<HTMLDivElement>(null);

  React.useEffect(() => {
    const animation = animateIfAllowed(overlayRef.current, {
      opacity: [0, 1],
      duration: 180,
      ease: "out(2)",
    });

    return () => stopAnimation(animation);
  }, []);

  return (
    <DialogPrimitive.Overlay
      ref={overlayRef}
      data-slot="dialog-overlay"
      data-testid="dialog-overlay"
      className={cn(
        "ui-overlay fixed inset-0 isolate z-50 duration-150 data-open:animate-in data-closed:animate-out data-closed:fade-out-0 data-open:fade-in-0 bg-black/90",
        className,
      )}
      {...props}
    />
  );
}

function ImageLightboxContent({
  className,
  children,
  ...props
}: React.ComponentProps<typeof DialogPrimitive.Content> & {
  className?: string;
}) {
  const contentRef = React.useRef<HTMLDivElement>(null);

  React.useEffect(() => {
    const animation = animateIfAllowed(contentRef.current, {
      opacity: [0, 1],
      scale: [0.95, 1],
      duration: 240,
      ease: "out(4)",
    });

    return () => stopAnimation(animation);
  }, []);

  return (
    <DialogPrimitive.Content
      ref={contentRef}
      data-slot="dialog-content"
      data-testid="dialog-content"
      className={cn(
        "fixed inset-0 z-50 flex items-center justify-center p-2 outline-none bg-transparent border-none shadow-none data-open:animate-in data-closed:animate-out",
        className,
      )}
      {...props}
    >
      {children}
    </DialogPrimitive.Content>
  );
}

export interface ImageLightboxProps {
  /** 是否打开 */
  open: boolean;
  /** 图片地址 */
  src: string;
  /** 图片 alt 文本 */
  alt?: string;
  /** 关闭回调 */
  onOpenChange: (open: boolean) => void;
}

export function ImageLightbox({
  open,
  src,
  alt,
  onOpenChange,
}: ImageLightboxProps) {
  const [scale, setScale] = React.useState(1);

  const zoomIn = () => {
    setScale((prev) => Math.min(prev + SCALE_STEP, MAX_SCALE));
  };

  const zoomOut = () => {
    setScale((prev) => Math.max(prev - SCALE_STEP, MIN_SCALE));
  };

  const resetZoom = () => {
    setScale(1);
  };

  return (
    <DialogPrimitive.Root open={open} onOpenChange={onOpenChange}>
      <ImageLightboxOverlay />
      <ImageLightboxContent>
        {/* 左上角：缩放控制 */}
        <div className="absolute top-4 left-4 z-10 flex flex-col gap-2">
          <button
            type="button"
            onClick={zoomOut}
            aria-label="缩小"
            disabled={scale <= MIN_SCALE}
            className={cn(
              "w-9 h-9 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 transition-colors backdrop-blur-sm disabled:opacity-50 disabled:cursor-not-allowed",
              scale <= MIN_SCALE && "opacity-50 cursor-not-allowed",
            )}
          >
            <ZoomOutIcon className="size-5" />
            <span className="sr-only">缩小</span>
          </button>
          <button
            type="button"
            onClick={zoomIn}
            aria-label="放大"
            disabled={scale >= MAX_SCALE}
            className={cn(
              "w-9 h-9 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 transition-colors backdrop-blur-sm disabled:opacity-50 disabled:cursor-not-allowed",
              scale >= MAX_SCALE && "opacity-50 cursor-not-allowed",
            )}
          >
            <ZoomInIcon className="size-5" />
            <span className="sr-only">放大</span>
          </button>
          <button
            type="button"
            onClick={resetZoom}
            aria-label="重置缩放"
            className="w-9 h-9 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 transition-colors backdrop-blur-sm"
          >
            <RotateCcwIcon className="size-5" />
            <span className="sr-only">重置缩放</span>
          </button>
        </div>

        {/* 右上角：关闭 */}
        <button
          type="button"
          onClick={() => onOpenChange(false)}
          aria-label="关闭图片预览"
          className="absolute top-4 right-4 z-10 w-10 h-10 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 transition-colors backdrop-blur-sm"
        >
          <XIcon className="size-5" />
          <span className="sr-only">关闭图片预览</span>
        </button>

        <img
          src={src}
          alt={alt ?? ""}
          className="max-w-[90vw] max-h-[90vh] object-contain rounded-md shadow-2xl transition-transform duration-200"
          style={{ transform: `scale(${scale})` }}
          aria-label={alt}
        />
      </ImageLightboxContent>
    </DialogPrimitive.Root>
  );
}
