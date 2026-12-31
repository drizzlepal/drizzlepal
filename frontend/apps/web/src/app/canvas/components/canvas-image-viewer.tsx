"use client";

import * as React from "react";
import { Maximize2, Minus, Plus, X } from "lucide-react";

import {
  beginPinch,
  fitImageToViewport,
  pinchToViewport,
  type CanvasPoint,
  type CanvasViewport,
  type ImageItem,
  type PinchState,
} from "@/lib/models/canvas-model";

/** 查看器缩放范围（相对适应屏幕尺寸）：10% ~ 1000%。 */
const VIEWER_MIN_ZOOM = 0.1;
const VIEWER_MAX_ZOOM = 10;
const VIEWER_LIMITS = { minZoom: VIEWER_MIN_ZOOM, maxZoom: VIEWER_MAX_ZOOM };

interface CanvasImageViewerProps {
  image: ImageItem;
  onClose: () => void;
}

/**
 * 画布图片全屏查看器：双击图片打开，黑底居中按屏幕适应（contain）。
 * 支持滚轮缩放（鼠标锚点）、双指捏合缩放（中点锚定）与拖拽平移；
 * ESC / 点击背景 / 关闭按钮退出。只读查看，不修改画布内容。
 */
export function CanvasImageViewer({ image, onClose }: CanvasImageViewerProps) {
  const overlayRef = React.useRef<HTMLDivElement | null>(null);
  const [transform, setTransform] = React.useState<CanvasViewport>({ x: 0, y: 0, zoom: 1 });
  const [naturalSize, setNaturalSize] = React.useState({ width: 0, height: 0 });
  const [viewportSize, setViewportSize] = React.useState({ width: 0, height: 0 });
  const [panning, setPanning] = React.useState(false);

  // 触摸指针追踪（屏幕中心坐标系），用于双指捏合
  const touchPointersRef = React.useRef(new Map<number, CanvasPoint>());
  const pinchRef = React.useRef<{ state: PinchState; ids: [number, number] } | null>(null);
  const panStartRef = React.useRef<{ startX: number; startY: number; originX: number; originY: number } | null>(null);
  const transformRef = React.useRef(transform);

  React.useEffect(() => {
    transformRef.current = transform;
  }, [transform]);

  // 加载原始尺寸（适应计算用；失败时退回画布上的显示尺寸）
  React.useEffect(() => {
    let cancelled = false;
    const probe = new window.Image();
    probe.onload = () => {
      if (!cancelled) {
        setNaturalSize({ width: probe.naturalWidth || 320, height: probe.naturalHeight || 240 });
      }
    };
    probe.src = image.src;
    return () => {
      cancelled = true;
      probe.onload = null;
    };
  }, [image.src]);

  // 视口尺寸追踪
  React.useEffect(() => {
    const update = () =>
      setViewportSize((prev) =>
        prev.width === window.innerWidth && prev.height === window.innerHeight
          ? prev
          : { width: window.innerWidth, height: window.innerHeight },
      );
    update();
    window.addEventListener("resize", update);
    return () => window.removeEventListener("resize", update);
  }, []);

  // 尺寸变化后重置视图（重新适应并居中）
  React.useEffect(() => {
    setTransform({ x: 0, y: 0, zoom: 1 });
  }, [naturalSize.width, naturalSize.height, viewportSize.width, viewportSize.height]);

  // ESC 关闭
  React.useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        event.preventDefault();
        onClose();
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [onClose]);

  // 滚轮缩放（原生监听避免 passive 限制），以鼠标为锚点
  React.useEffect(() => {
    const el = overlayRef.current;
    if (!el) return;
    const onWheel = (event: WheelEvent) => {
      event.preventDefault();
      const rect = el.getBoundingClientRect();
      const cursorX = event.clientX - (rect.left + rect.width / 2);
      const cursorY = event.clientY - (rect.top + rect.height / 2);
      const factor = Math.exp(-event.deltaY * 0.002);
      setTransform((prev) => {
        const zoom = Math.min(VIEWER_MAX_ZOOM, Math.max(VIEWER_MIN_ZOOM, prev.zoom * factor));
        const worldX = (cursorX - prev.x) / prev.zoom;
        const worldY = (cursorY - prev.y) / prev.zoom;
        return { zoom, x: cursorX - worldX * zoom, y: cursorY - worldY * zoom };
      });
    };
    el.addEventListener("wheel", onWheel, { passive: false });
    return () => el.removeEventListener("wheel", onWheel);
  }, []);

  /** 屏幕 client 坐标 → 屏幕中心坐标系。 */
  const toCenteredPoint = React.useCallback((clientX: number, clientY: number): CanvasPoint => {
    const rect = overlayRef.current?.getBoundingClientRect();
    return {
      x: clientX - (rect ? rect.left + rect.width / 2 : 0),
      y: clientY - (rect ? rect.top + rect.height / 2 : 0),
    };
  }, []);

  const beginPinchFromTouch = React.useCallback(() => {
    const points = [...touchPointersRef.current.values()];
    const ids = [...touchPointersRef.current.keys()];
    if (points.length < 2 || ids.length < 2) return false;
    pinchRef.current = {
      state: beginPinch(points[0]!, points[1]!, transformRef.current),
      ids: [ids[0]!, ids[1]!],
    };
    return true;
  }, []);

  const handlePointerDownCapture = (event: React.PointerEvent<HTMLDivElement>) => {
    if (event.pointerType !== "touch") return;
    touchPointersRef.current.set(event.pointerId, toCenteredPoint(event.clientX, event.clientY));
    if (pinchRef.current) {
      event.stopPropagation();
      event.preventDefault();
      return;
    }
    if (touchPointersRef.current.size === 2) {
      panStartRef.current = null;
      if (beginPinchFromTouch()) {
        event.stopPropagation();
        event.preventDefault();
        return;
      }
    }
  };

  const handlePointerMoveCapture = (event: React.PointerEvent<HTMLDivElement>) => {
    if (!touchPointersRef.current.has(event.pointerId)) return;
    touchPointersRef.current.set(event.pointerId, toCenteredPoint(event.clientX, event.clientY));
    if (!pinchRef.current) return;
    const points = [...touchPointersRef.current.values()];
    if (points.length < 2) return;
    setTransform(pinchToViewport(pinchRef.current.state, points[0]!, points[1]!, VIEWER_LIMITS));
    event.stopPropagation();
    event.preventDefault();
  };

  const handlePointerUpCapture = (event: React.PointerEvent<HTMLDivElement>) => {
    if (!touchPointersRef.current.has(event.pointerId)) return;
    touchPointersRef.current.delete(event.pointerId);
    if (!pinchRef.current) return;
    const { ids } = pinchRef.current;
    if (event.pointerId !== ids[0] && event.pointerId !== ids[1]) {
      event.stopPropagation();
      return;
    }
    const remaining = [...touchPointersRef.current.keys()];
    if (remaining.length >= 2) {
      beginPinchFromTouch();
    } else if (remaining.length === 1) {
      pinchRef.current = null;
      // 剩单指转平移：起点取剩余指的 client 坐标（中心坐标 + 屏幕中心）
      const rect = overlayRef.current?.getBoundingClientRect();
      const centerX = rect ? rect.left + rect.width / 2 : 0;
      const centerY = rect ? rect.top + rect.height / 2 : 0;
      const rest = touchPointersRef.current.get(remaining[0]!);
      setPanning(true);
      panStartRef.current = {
        startX: (rest?.x ?? 0) + centerX,
        startY: (rest?.y ?? 0) + centerY,
        originX: transformRef.current.x,
        originY: transformRef.current.y,
      };
    } else {
      pinchRef.current = null;
    }
    event.stopPropagation();
  };

  // 鼠标 / 单指拖拽平移（双指捏合已在上层 capture 处理）
  const handlePointerDown = (event: React.PointerEvent<HTMLDivElement>) => {
    if (event.button !== 0 && event.pointerType === "mouse") return;
    if (pinchRef.current) return;
    event.stopPropagation();
    setPanning(true);
    panStartRef.current = {
      startX: event.clientX,
      startY: event.clientY,
      originX: transformRef.current.x,
      originY: transformRef.current.y,
    };
    try {
      (event.currentTarget as HTMLElement).setPointerCapture(event.pointerId);
    } catch {
      // 指针已释放时捕获失败不影响主流程
    }
  };

  const handlePointerMove = (event: React.PointerEvent<HTMLDivElement>) => {
    if (!panning || !panStartRef.current || pinchRef.current) return;
    const start = panStartRef.current;
    setTransform((prev) => ({
      ...prev,
      x: start.originX + (event.clientX - start.startX),
      y: start.originY + (event.clientY - start.startY),
    }));
  };

  const endPan = (event: React.PointerEvent<HTMLDivElement>) => {
    if (!panning) return;
    setPanning(false);
    panStartRef.current = null;
    try {
      const el = event.currentTarget as HTMLElement;
      if (el.hasPointerCapture(event.pointerId)) {
        el.releasePointerCapture(event.pointerId);
      }
    } catch {
      // 忽略已释放的情况
    }
  };

  const fit = fitImageToViewport(
    naturalSize.width || image.width,
    naturalSize.height || image.height,
    viewportSize.width || 800,
    viewportSize.height || 600,
  );

  return (
    <div
      ref={overlayRef}
      data-canvas-image-viewer
      className="fixed inset-0 z-50 flex touch-none items-center justify-center overflow-hidden bg-black/85 backdrop-blur-sm"
      onPointerDownCapture={handlePointerDownCapture}
      onPointerMoveCapture={handlePointerMoveCapture}
      onPointerUpCapture={handlePointerUpCapture}
      onPointerCancelCapture={handlePointerUpCapture}
      onPointerDown={(event) => {
        // 点击背景关闭；点在图片/按钮上不关
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <img
        src={image.src}
        alt={`全屏查看：${image.src}`}
        draggable={false}
        className={panning ? "block max-w-none cursor-grabbing select-none" : "block max-w-none cursor-grab select-none"}
        style={{
          width: fit.width,
          height: fit.height,
          transform: `translate(${transform.x}px, ${transform.y}px) scale(${transform.zoom})`,
        }}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={endPan}
        onPointerCancel={endPan}
        onDoubleClick={(event) => event.stopPropagation()}
      />

      <div
        className="absolute right-4 top-4 flex items-center gap-1 rounded-2xl border border-white/15 bg-black/60 p-1.5 text-white/90 shadow-lg"
        onPointerDown={(event) => event.stopPropagation()}
        onDoubleClick={(event) => event.stopPropagation()}
      >
        <button
          type="button"
          title="缩小（20%）"
          aria-label="缩小"
          onClick={() =>
            setTransform((prev) => ({
              ...prev,
              zoom: Math.max(VIEWER_MIN_ZOOM, prev.zoom / 1.2),
            }))
          }
          className="inline-flex size-9 items-center justify-center rounded-lg transition-colors hover:bg-white/15"
        >
          <Minus className="size-4" />
        </button>
        <button
          type="button"
          title="放大（20%）"
          aria-label="放大"
          onClick={() =>
            setTransform((prev) => ({
              ...prev,
              zoom: Math.min(VIEWER_MAX_ZOOM, prev.zoom * 1.2),
            }))
          }
          className="inline-flex size-9 items-center justify-center rounded-lg transition-colors hover:bg-white/15"
        >
          <Plus className="size-4" />
        </button>
        <button
          type="button"
          title="重置视图（适应屏幕）"
          aria-label="重置视图"
          onClick={() => setTransform({ x: 0, y: 0, zoom: 1 })}
          className="inline-flex size-9 items-center justify-center rounded-lg transition-colors hover:bg-white/15"
        >
          <Maximize2 className="size-4" />
        </button>
        <div className="mx-0.5 h-5 w-px bg-white/15" />
        <button
          type="button"
          title="关闭（ESC）"
          aria-label="关闭全屏查看"
          onClick={onClose}
          className="inline-flex size-9 items-center justify-center rounded-lg transition-colors hover:bg-white/15"
        >
          <X className="size-4" />
        </button>
      </div>

      <div className="pointer-events-none absolute bottom-4 left-1/2 -translate-x-1/2 rounded-xl border border-white/10 bg-black/60 px-3 py-1.5 text-xs text-white/80">
        滚轮 / 双指捏合缩放 · 拖拽平移 · {Math.round(transform.zoom * 100)}%
      </div>
    </div>
  );
}
