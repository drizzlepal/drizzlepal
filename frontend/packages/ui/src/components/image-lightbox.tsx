"use client";

import * as React from "react";
import { Dialog as DialogPrimitive } from "radix-ui";
import { XIcon, ZoomInIcon, ZoomOutIcon, RotateCcwIcon, Minimize2Icon } from "lucide-react";

import { cn } from "../lib/utils";
import { animateIfAllowed, stopAnimation } from "../lib/motion";

const SCALE_STEP = 0.25;
const MIN_SCALE = 0.5;
const MINIMAP_SIZE = { w: 150, h: 112 };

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

  // 同时暴露内部 DialogPrimitive.Content 的 ref 和外部传入的 ref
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
      {/* 无障碍标题：供屏幕阅读器识别，视觉上隐藏 */}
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
  const [showMinimap, setShowMinimap] = React.useState(true);
  const imgRef = React.useRef<HTMLImageElement>(null);
  const contentRef = React.useRef<HTMLDivElement>(null);
  const [imgRect, setImgRect] = React.useState<DOMRect | null>(null);
  const [containerRect, setContainerRect] = React.useState<DOMRect | null>(null);
  const isDragging = React.useRef(false);
  const startPos = React.useRef({ x: 0, y: 0 });
  const startTranslate = React.useRef({ x: 0, y: 0 });

  const translateRef = React.useRef(translate);
  translateRef.current = translate;

  const zoomIn = () => {
    setScale((prev) => prev + SCALE_STEP);
  };

  const zoomOut = () => {
    setScale((prev) => Math.max(prev - SCALE_STEP, MIN_SCALE));
  };

  const resetView = () => {
    setScale(1);
    setTranslate({ x: 0, y: 0 });
  };

  // 当缩放/平移/打开状态变化时，重新测量图片和容器尺寸
  React.useEffect(() => {
    if (!open) return;
    const img = imgRef.current;
    const container = contentRef.current;
    const raf = requestAnimationFrame(() => {
      if (img) setImgRect(img.getBoundingClientRect());
      if (container) setContainerRect(container.getBoundingClientRect());
    });
    return () => cancelAnimationFrame(raf);
  }, [open, scale, translate.x, translate.y]);

  // 图片鼠标按下：开始拖动，直接注册全局监听器（ref 变化不会触发 useEffect，所以不能依赖 effect 来添加监听器）
  const onImgMouseDown = (e: React.MouseEvent) => {
    if (e.button !== 0) return;
    e.preventDefault();
    e.stopPropagation();
    isDragging.current = true;
    startPos.current = { x: e.clientX, y: e.clientY };
    startTranslate.current = { ...translateRef.current };
    imgRef.current?.style.setProperty("cursor", "grabbing");

    const handleMove = (ev: MouseEvent) => {
      if (!isDragging.current) return;
      const dx = ev.clientX - startPos.current.x;
      const dy = ev.clientY - startPos.current.y;
      setTranslate({
        x: startTranslate.current.x + dx,
        y: startTranslate.current.y + dy,
      });
    };
    const handleUp = () => {
      isDragging.current = false;
      imgRef.current?.style.setProperty("cursor", "grab");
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
    e.stopPropagation();
    isDragging.current = true;
    startPos.current = { x: touch.clientX, y: touch.clientY };
    startTranslate.current = { ...translateRef.current };

    const handleMove = (ev: Event) => {
      if (!isDragging.current) return;
      const t = (ev as TouchEvent).touches[0];
      if (!t) return;
      ev.preventDefault();
      const dx = t.clientX - startPos.current.x;
      const dy = t.clientY - startPos.current.y;
      setTranslate({
        x: startTranslate.current.x + dx,
        y: startTranslate.current.y + dy,
      });
    };
    const handleEnd = () => {
      isDragging.current = false;
      window.removeEventListener("touchmove", handleMove as EventListener, false);
      window.removeEventListener("touchend", handleEnd as EventListener, false);
    };
    window.addEventListener("touchmove", handleMove as unknown as EventListener, false);
    window.addEventListener("touchend", handleEnd as unknown as EventListener, false);
  };

  const onImgTouchMove = (e: React.TouchEvent) => {
    // 触摸移动由全局监听器处理，这里仅保留防止 React 警告
  };

  const onImgTouchEnd = () => {
    isDragging.current = false;
  };

  // 全局监听器已在 onImgMouseDown / onImgTouchStart 中直接注册，无需 useEffect

  // 点击 mini-map 跳转到对应位置
  const onMinimapClick = (e: React.MouseEvent) => {
    if (!imgRect || !containerRect) return;
    const rect = e.currentTarget.getBoundingClientRect();
    const mx = e.clientX - rect.left;
    const my = e.clientY - rect.top;

    // mini-map 中图片的实际显示尺寸（object-contain）
    const mapScale = Math.min(
      MINIMAP_SIZE.w / imgRect.width,
      MINIMAP_SIZE.h / imgRect.height,
    );
    const mapImgW = imgRect.width * mapScale;
    const mapImgH = imgRect.height * mapScale;
    const mapImgX = (MINIMAP_SIZE.w - mapImgW) / 2;
    const mapImgY = (MINIMAP_SIZE.h - mapImgH) / 2;

    // 点击位置相对于 mini-map 中图片的位置
    const relX = (mx - mapImgX) / mapImgW;
    const relY = (my - mapImgY) / mapImgH;

    // 计算图片在该位置时，视口应居中的 translate
    const viewW = containerRect.width;
    const viewH = containerRect.height;
    const imgW = imgRect.width;
    const imgH = imgRect.height;

    // 目标位置：图片中 relX, relY 处应居中于视口
    const targetImgX = relX * imgW;
    const targetImgY = relY * imgH;
    setTranslate({
      x: viewW / 2 - targetImgX,
      y: viewH / 2 - targetImgY,
    });
  };

  // 计算 mini-map 中视口指示器的位置和大小
  let minimapViewport = { x: 0, y: 0, w: 0, h: 0 };
  if (imgRect && containerRect) {
    const mapScale = Math.min(
      MINIMAP_SIZE.w / imgRect.width,
      MINIMAP_SIZE.h / imgRect.height,
    );
    const mapImgW = imgRect.width * mapScale;
    const mapImgH = imgRect.height * mapScale;
    const mapImgX = (MINIMAP_SIZE.w - mapImgW) / 2;
    const mapImgY = (MINIMAP_SIZE.h - mapImgH) / 2;

    const vpW = Math.min(containerRect.width, imgRect.width);
    const vpH = Math.min(containerRect.height, imgRect.height);

    const imgLeftInContainer =
      (containerRect.width - imgRect.width) / 2 + translate.x;
    const imgTopInContainer =
      (containerRect.height - imgRect.height) / 2 + translate.y;
    const vpLeftInImg = -imgLeftInContainer;
    const vpTopInImg = -imgTopInContainer;

    minimapViewport = {
      x: mapImgX + vpLeftInImg * mapScale,
      y: mapImgY + vpTopInImg * mapScale,
      w: vpW * mapScale,
      h: vpH * mapScale,
    };
  }

  const transform = `scale(${scale}) translate(${translate.x}px, ${translate.y}px)`;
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
          className="max-w-[90vw] max-h-[90vh] object-contain rounded-md shadow-2xl transition-transform duration-200 cursor-grab"
          style={{ transform, cursor: "grab" }}
          aria-label={alt}
          onMouseDown={onImgMouseDown}
          onMouseUp={onImgMouseUp}
          onTouchStart={onImgTouchStart}
          onTouchMove={onImgTouchMove}
          onTouchEnd={onImgTouchEnd}
        />

        {/* 右下角：迷你地图（显示当前视口位置） */}
        {showMinimap && imgRect && containerRect && (
          <div className="absolute bottom-4 right-4 z-20 flex flex-col items-end gap-1">
            <div
              onClick={onMinimapClick}
              onMouseDown={(e) => e.stopPropagation()}
              className="relative w-[150px] h-[112px] rounded-md bg-black/60 border border-white/20 backdrop-blur-sm overflow-hidden"
            >
              <img
                src={src}
                alt="缩略图"
                className="w-full h-full object-contain"
                aria-hidden="true"
              />
              {/* 视口指示器 */}
              <div
                className="absolute border-2 border-white pointer-events-none"
                style={{
                  left: minimapViewport.x,
                  top: minimapViewport.y,
                  width: minimapViewport.w,
                  height: minimapViewport.h,
                }}
              />
            </div>
            <button
              type="button"
              onClick={() => setShowMinimap(false)}
              aria-label="隐藏迷你地图"
              className="w-6 h-6 rounded-full bg-black/60 text-white flex items-center justify-center text-[0.55rem] hover:bg-black/80 transition-colors"
            >
              <Minimize2Icon className="size-3.5" />
              <span className="sr-only">隐藏迷你地图</span>
            </button>
          </div>
        )}
      </ImageLightboxContent>
    </DialogPrimitive.Root>
  );
}
