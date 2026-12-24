"use client";

import * as React from "react";
import { Dialog as DialogPrimitive } from "radix-ui";
import { XIcon } from "lucide-react";

import { cn } from "../lib/utils";
import { animateIfAllowed, stopAnimation } from "../lib/motion";
import { Button } from "./button";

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
  return (
    <DialogPrimitive.Root open={open} onOpenChange={onOpenChange}>
      <ImageLightboxOverlay />
      <ImageLightboxContent>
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
          className="max-w-[90vw] max-h-[90vh] object-contain rounded-md shadow-2xl"
          aria-label={alt}
        />
      </ImageLightboxContent>
    </DialogPrimitive.Root>
  );
}
