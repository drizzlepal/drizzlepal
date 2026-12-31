"use client";

import * as React from "react";

import { cn } from "@workspace/ui/lib/utils";
import {
  computeMinimapProjection,
  computeWorldBounds,
  itemBounds,
  pointsToPath,
  worldFromMinimapPoint,
  type CanvasItem,
  type CanvasPoint,
  type CanvasViewport,
} from "@/lib/models/canvas-model";

const MINIMAP_WIDTH = 160;
const MINIMAP_HEIGHT = 120;
const MINIMAP_PADDING = 8;

/** 图片元素在小地图中的占位色块（不加载真实图片）。 */
const IMAGE_PLACEHOLDER_FILL = "rgba(148, 163, 184, 0.35)";
const IMAGE_PLACEHOLDER_STROKE = "rgba(148, 163, 184, 0.8)";

interface CanvasMinimapProps {
  items: CanvasItem[];
  view: CanvasViewport;
  canvasWidth: number;
  canvasHeight: number;
  /** 视口中心移动到指定世界坐标（zoom 保持不变）。 */
  onViewportCenter: (worldPoint: CanvasPoint) => void;
}

/**
 * 无限画布小地图：右下角缩略展示全部内容与当前视口位置。
 * 笔迹按真实路径渲染，文字/图片渲染为简化色块（图片不产生网络加载）；
 * 点击或按住拖拽可把视口定位到对应世界坐标。
 */
export function CanvasMinimap({
  items,
  view,
  canvasWidth,
  canvasHeight,
  onViewportCenter,
}: CanvasMinimapProps) {
  const containerRef = React.useRef<HTMLDivElement | null>(null);
  const [dragging, setDragging] = React.useState(false);

  // 空画布时以视口自身区域为参照，保证视口框仍完整可见
  const zoom = view.zoom > 0 ? view.zoom : 1;
  const viewportWorld = {
    left: -view.x / zoom,
    top: -view.y / zoom,
    right: (canvasWidth - view.x) / zoom,
    bottom: (canvasHeight - view.y) / zoom,
  };
  const bounds = computeWorldBounds(items) ?? viewportWorld;
  // O(1) 纯算术，无需 useMemo（bounds 每次渲染都是新对象，memo 依赖无法稳定）
  const projection = computeMinimapProjection(
    bounds,
    MINIMAP_WIDTH,
    MINIMAP_HEIGHT,
    MINIMAP_PADDING,
  );

  const toWorldPoint = React.useCallback(
    (clientX: number, clientY: number): CanvasPoint | null => {
      const rect = containerRef.current?.getBoundingClientRect();
      if (!rect) return null;
      return worldFromMinimapPoint(
        { x: clientX - rect.left, y: clientY - rect.top },
        projection,
      );
    },
    [projection],
  );

  const handlePointerDown = (event: React.PointerEvent<HTMLDivElement>) => {
    // 阻断主画布工具（画笔/文字/橡皮等）响应小地图上的指针
    event.stopPropagation();
    event.preventDefault();
    const point = toWorldPoint(event.clientX, event.clientY);
    if (point) onViewportCenter(point);
    setDragging(true);
    try {
      containerRef.current?.setPointerCapture(event.pointerId);
    } catch {
      // 指针已释放时捕获失败不影响主流程
    }
  };

  const handlePointerMove = (event: React.PointerEvent<HTMLDivElement>) => {
    if (!dragging) return;
    event.stopPropagation();
    const point = toWorldPoint(event.clientX, event.clientY);
    if (point) onViewportCenter(point);
  };

  const endDrag = (event: React.PointerEvent<HTMLDivElement>) => {
    if (!dragging) return;
    event.stopPropagation();
    setDragging(false);
    try {
      if (containerRef.current?.hasPointerCapture(event.pointerId)) {
        containerRef.current.releasePointerCapture(event.pointerId);
      }
    } catch {
      // 忽略已释放的情况
    }
  };

  // 视口矩形世界坐标（无 margin，精确反映可见区域）
  const viewportRect = {
    x: -view.x / zoom,
    y: -view.y / zoom,
    width: canvasWidth / zoom,
    height: canvasHeight / zoom,
  };
  // g 内部整体被 scale 缩放，除以 scale 保持小地图上约 1.5px 的屏幕线宽
  const viewportStrokeWidth = 1.5 / projection.scale;

  return (
    <div
      ref={containerRef}
      data-canvas-minimap
      className={cn(
        "absolute bottom-4 right-4 z-20 touch-none overflow-hidden rounded-xl border border-border bg-background/85 shadow-lg backdrop-blur",
        dragging ? "cursor-grabbing" : "cursor-pointer",
      )}
      style={{ width: MINIMAP_WIDTH, height: MINIMAP_HEIGHT }}
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={endDrag}
      onPointerCancel={endDrag}
      onLostPointerCapture={() => setDragging(false)}
    >
      <svg
        width={MINIMAP_WIDTH}
        height={MINIMAP_HEIGHT}
        aria-label="画布小地图"
        className="block"
      >
        <g transform={`translate(${projection.offsetX} ${projection.offsetY}) scale(${projection.scale})`}>
          {items.map((item) => {
            if (item.kind === "stroke") {
              return (
                <path
                  key={item.id}
                  d={pointsToPath(item.points)}
                  fill="none"
                  stroke={item.color}
                  strokeWidth={item.width}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              );
            }
            const b = itemBounds(item);
            if (item.kind === "text") {
              return (
                <rect
                  key={item.id}
                  x={b.left}
                  y={b.top}
                  width={b.right - b.left}
                  height={b.bottom - b.top}
                  fill={item.color}
                  rx={Math.min(2 / projection.scale, 4)}
                />
              );
            }
            return (
              <rect
                key={item.id}
                x={b.left}
                y={b.top}
                width={b.right - b.left}
                height={b.bottom - b.top}
                fill={IMAGE_PLACEHOLDER_FILL}
                stroke={IMAGE_PLACEHOLDER_STROKE}
                strokeWidth={1 / projection.scale}
                rx={Math.min(2 / projection.scale, 4)}
              />
            );
          })}
          <rect
            data-canvas-minimap-viewport
            x={viewportRect.x}
            y={viewportRect.y}
            width={viewportRect.width}
            height={viewportRect.height}
            fill="rgba(37, 99, 235, 0.08)"
            stroke="rgba(37, 99, 235, 0.9)"
            strokeWidth={viewportStrokeWidth}
          />
        </g>
      </svg>
    </div>
  );
}
