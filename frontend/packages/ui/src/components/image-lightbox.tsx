"use client";

import * as React from "react";
import { Dialog as DialogPrimitive } from "radix-ui";
import { XIcon, ZoomInIcon, ZoomOutIcon, RotateCcwIcon } from "lucide-react";

import { cn } from "../lib/utils";
import { animateIfAllowed, stopAnimation } from "../lib/motion";

const SCALE_STEP = 0.25;
const MIN_SCALE = 0.5;

const ImageLightboxContent = React.forwardRef<
  HTMLDivElement,
  React.ComponentProps<typeof DialogPrimitive.Content> & {
    className?: string;
  }
>(({ className, children, ...props }, ref) => {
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

  React.useImperativeHandle(ref, () => contentRef.current!);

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
      <DialogPrimitive.Title className="sr-only">图片预览</DialogPrimitive.Title>
      {children}
    </DialogPrimitive.Content>
  );
});

ImageLightboxContent.displayName = "ImageLightboxContent";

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
  const [translate, setTranslate] = React.useState({ x: 0, y: 0 });
  const imgRef = React.useRef<HTMLImageElement>(null);
  const contentRef = React.useRef<HTMLDivElement>(null);
  const isDragging = React.useRef(false);
  const startPos = React.useRef({ x: 0, y: 0 });
  const startTranslate = React.useRef({ x: 0, y: 0 });

  // 用 ref 存储当前平移值，拖动时直接操作 DOM style，避免 React state 重渲染导致的跟手延迟
  const currentTranslate = React.useRef({ x: 0, y: 0 });
  currentTranslate.current = { ...translate };

  const zoomIn = () => {
    setScale((prev) => prev + SCALE_STEP);
  };

  const zoomOut = () => {
    setScale((prev) => Math.max(prev - SCALE_STEP, MIN_SCALE));
  };

  const resetView = () => {
    setScale(1);
    setTranslate({ x: 0, y: 0 });
    currentTranslate.current = { x: 0, y: 0 };
    if (imgRef.current) {
      imgRef.current.style.transform = "scale(1) translate(0px, 0px)";
    }
  };

  const applyTransform = (s: number, tx: number, ty: number) => {
    if (imgRef.current) {
      imgRef.current.style.transform = `scale(${s}) translate(${tx}px, ${ty}px)`;
    }
  };

  // 计算拖动边界：图片中心始终在容器范围内，确保图片不会完全拖出屏幕
  const clampTranslate = (tx: number, ty: number, imgW: number, imgH: number, viewW: number, viewH: number) => {
    // 图片中心在容器中的位置 = viewW/2 + tx, viewH/2 + ty
    // 限制图片中心在容器内：|tx| <= imgW/2, |ty| <= imgH/2
    // 当图片比容器小时（imgW <= viewW），不限制拖动（图片本身就小，无需拖动）
    let nx = tx;
    let ny = ty;
    if (imgW > viewW) {
      nx = Math.max(Math.min(tx, imgW / 2), -imgW / 2);
    } else {
      nx = 0;
    }
    if (imgH > viewH) {
      ny = Math.max(Math.min(ty, imgH / 2), -imgH / 2);
    } else {
      ny = 0;
    }
    return { x: nx, y: ny };
  };

  // 初始化：将当前 translate 应用到 img 元素
  React.useEffect(() => {
    applyTransform(scale, translate.x, translate.y);
    currentTranslate.current = { ...translate };
  }, [scale, translate.x, translate.y]);

  // 图片鼠标按下：开始拖动，直接操作 DOM style 实时跟随鼠标
  const onImgMouseDown = (e: React.MouseEvent) => {
    if (e.button !== 0) return;
    e.preventDefault();
    e.stopPropagation();
    const img = imgRef.current;
    const container = contentRef.current;
    if (!img || !container) return;
    isDragging.current = true;
    startPos.current = { x: e.clientX, y: e.clientY };
    startTranslate.current = { ...currentTranslate.current };
    img.style.setProperty("cursor", "grabbing");

    const imgRect = img.getBoundingClientRect();
    const containerRect = container.getBoundingClientRect();

    // 视觉上的放大后尺寸（getBoundingClientRect 不包含 transform 影响）
    const visualImgW = imgRect.width * scale;
    const visualImgH = imgRect.height * scale;

    const handleMove = (ev: MouseEvent) => {
      if (!isDragging.current) return;
      const dx = ev.clientX - startPos.current.x;
      const dy = ev.clientY - startPos.current.y;
      const clamped = clampTranslate(
        startTranslate.current.x + dx,
        startTranslate.current.y + dy,
        visualImgW,
        visualImgH,
        containerRect.width,
        containerRect.height,
      );
      currentTranslate.current = clamped;
      applyTransform(scale, clamped.x, clamped.y);
    };
    const handleUp = () => {
      isDragging.current = false;
      setTranslate(currentTranslate.current);
      img.style.setProperty("cursor", "grab");
      window.removeEventListener("mousemove", handleMove);
      window.removeEventListener("mouseup", handleUp);
    };
    window.addEventListener("mousemove", handleMove);
    window.addEventListener("mouseup", handleUp);
  };

  const onImgMouseUp = () => {
    isDragging.current = false;
    imgRef.current?.style.setProperty("cursor", "grab");
  };

  const onImgTouchStart = (e: React.TouchEvent) => {
    const touch = e.touches[0];
    if (!touch) return;
    const img = imgRef.current;
    const container = contentRef.current;
    if (!img || !container) return;
    e.stopPropagation();
    isDragging.current = true;
    startPos.current = { x: touch.clientX, y: touch.clientY };
    startTranslate.current = { ...currentTranslate.current };

    const imgRect = img.getBoundingClientRect();
    const containerRect = container.getBoundingClientRect();

    // 视觉上的放大后尺寸（getBoundingClientRect 不包含 transform 影响）
    const visualImgW = imgRect.width * scale;
    const visualImgH = imgRect.height * scale;

    const handleMove = (ev: Event) => {
      if (!isDragging.current) return;
      const t = (ev as TouchEvent).touches[0];
      if (!t) return;
      ev.preventDefault();
      const dx = t.clientX - startPos.current.x;
      const dy = t.clientY - startPos.current.y;
      const clamped = clampTranslate(
        startTranslate.current.x + dx,
        startTranslate.current.y + dy,
        visualImgW,
        visualImgH,
        containerRect.width,
        containerRect.height,
      );
      currentTranslate.current = clamped;
      applyTransform(scale, clamped.x, clamped.y);
    };
    const handleEnd = () => {
      isDragging.current = false;
      setTranslate(currentTranslate.current);
      window.removeEventListener(
        "touchmove",
        handleMove as unknown as EventListener,
        false,
      );
      window.removeEventListener(
        "touchend",
        handleEnd as unknown as EventListener,
        false,
      );
    };
    window.addEventListener(
      "touchmove",
      handleMove as unknown as EventListener,
      false,
    );
    window.addEventListener(
      "touchend",
      handleEnd as unknown as EventListener,
      false,
    );
  };

  const onImgTouchMove = (e: React.TouchEvent) => {
    // 触摸移动由全局监听器处理
  };

  const onImgTouchEnd = () => {
    isDragging.current = false;
  };

  const percent = Math.round(scale * 100);

  return (
    <DialogPrimitive.Root open={open} onOpenChange={onOpenChange}>
      <ImageLightboxOverlay />
      <ImageLightboxContent ref={contentRef}>
        {/* 右上角：关闭按钮（最上面） */}
        <button
          type="button"
          onClick={() => onOpenChange(false)}
          aria-label="关闭图片预览"
          className="absolute top-4 right-4 z-20 w-10 h-10 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 transition-colors backdrop-blur-sm"
        >
          <XIcon className="size-5" />
          <span className="sr-only">关闭图片预览</span>
        </button>

        {/* 关闭按钮下方：缩放控制（垂直排列） */}
        <div className="absolute top-16 right-4 z-20 flex flex-col gap-2">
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
            className="w-9 h-9 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 transition-colors backdrop-blur-sm"
          >
            <ZoomInIcon className="size-5" />
            <span className="sr-only">放大</span>
          </button>
          <button
            type="button"
            onClick={resetView}
            aria-label="重置缩放和位置"
            className="w-9 h-9 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 transition-colors backdrop-blur-sm"
          >
            <RotateCcwIcon className="size-5" />
            <span className="sr-only">重置缩放和位置</span>
          </button>
          <div className="w-9 h-9 rounded-full bg-black/60 text-white flex items-center justify-center text-[0.65rem] font-medium backdrop-blur-sm">
            {percent}%
          </div>
        </div>

        <img
          ref={imgRef}
          src={src}
          alt={alt ?? ""}
          className="max-w-[90vw] max-h-[90vh] object-contain rounded-md shadow-2xl cursor-grab"
          style={{ cursor: "grab" }}
          aria-label={alt}
          onMouseDown={onImgMouseDown}
          onMouseUp={onImgMouseUp}
          onTouchStart={onImgTouchStart}
          onTouchMove={onImgTouchMove}
          onTouchEnd={onImgTouchEnd}
        />
      </ImageLightboxContent>
    </DialogPrimitive.Root>
  );
}
