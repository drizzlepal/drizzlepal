"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Loader2, RefreshCw } from "lucide-react";

// ==================== 骨架屏组件 ====================

interface SkeletonProps {
  className?: string;
}

export function Skeleton({ className }: SkeletonProps) {
  return (
    <div className={cn("animate-pulse rounded bg-muted", className)} />
  );
}

// ==================== 表格骨架屏 ====================

interface TableSkeletonProps {
  rows?: number;
  columns?: number;
  className?: string;
}

export function TableSkeleton({ rows = 5, columns = 5, className }: TableSkeletonProps) {
  return (
    <div className={cn("space-y-3", className)}>
      {/* 表头骨架 */}
      <div className="flex gap-4 border-b pb-2">
        {Array.from({ length: columns }).map((_, i) => (
          <Skeleton key={`header-${i}`} className="h-4 flex-1" />
        ))}
      </div>

      {/* 表格行骨架 */}
      {Array.from({ length: rows }).map((_, rowIndex) => (
        <div key={`row-${rowIndex}`} className="flex gap-4">
          {Array.from({ length: columns }).map((_, colIndex) => (
            <Skeleton
              key={`cell-${rowIndex}-${colIndex}`}
              className={cn(
                "h-4",
                colIndex === 0 ? "w-24" : "flex-1"
              )}
            />
          ))}
        </div>
      ))}
    </div>
  );
}

// ==================== 卡片骨架屏 ====================

interface CardSkeletonProps {
  className?: string;
}

export function CardSkeleton({ className }: CardSkeletonProps) {
  return (
    <div className={cn("rounded-lg border p-4 space-y-3", className)}>
      <div className="flex items-center gap-3">
        <Skeleton className="size-8 rounded-full" />
        <div className="flex-1 space-y-2">
          <Skeleton className="h-4 w-1/3" />
          <Skeleton className="h-3 w-1/2" />
        </div>
        <Skeleton className="h-6 w-16 rounded-full" />
      </div>
      <Skeleton className="h-3 w-full" />
      <Skeleton className="h-3 w-3/4" />
    </div>
  );
}

// ==================== 详情骨架屏 ====================

interface DetailSkeletonProps {
  className?: string;
}

export function DetailSkeleton({ className }: DetailSkeletonProps) {
  return (
    <div className={cn("space-y-4", className)}>
      {/* 标题骨架 */}
      <div className="flex items-center gap-3">
        <Skeleton className="h-6 w-32" />
        <Skeleton className="h-5 w-16 rounded-full" />
      </div>

      {/* 统计骨架 */}
      <div className="flex gap-4">
        <Skeleton className="h-4 w-20" />
        <Skeleton className="h-4 w-16" />
        <Skeleton className="h-4 w-16" />
      </div>

      {/* Tabs 骨架 */}
      <Skeleton className="h-10 w-64" />

      {/* 内容骨架 */}
      <div className="space-y-3">
        {Array.from({ length: 3 }).map((_, i) => (
          <CardSkeleton key={i} />
        ))}
      </div>
    </div>
  );
}

// ==================== 时间线骨架屏 ====================

interface TimelineSkeletonProps {
  items?: number;
  className?: string;
}

export function TimelineSkeleton({ items = 4, className }: TimelineSkeletonProps) {
  return (
    <div className={cn("space-y-4 pl-6", className)}>
      {Array.from({ length: items }).map((_, i) => (
        <div key={i} className="relative">
          {/* 时间线节点 */}
          <div className="absolute -left-6 top-1 size-3 rounded-full border bg-background" />
          {/* 时间线轴 */}
          {i < items - 1 && (
            <div className="absolute -left-[19px] top-4 bottom-0 w-px bg-border" />
          )}
          {/* 内容骨架 */}
          <div className="space-y-2 rounded-lg border p-3">
            <div className="flex items-center justify-between">
              <Skeleton className="h-4 w-24" />
              <Skeleton className="h-3 w-16" />
            </div>
            <Skeleton className="h-3 w-full" />
          </div>
        </div>
      ))}
    </div>
  );
}

// ==================== 加载指示器 ====================

interface LoadingIndicatorProps {
  text?: string;
  size?: "sm" | "md" | "lg";
  className?: string;
}

export function LoadingIndicator({ text, size = "md", className }: LoadingIndicatorProps) {
  const iconSize = size === "sm" ? "size-4" : size === "md" ? "size-6" : "size-8";

  return (
    <div className={cn("flex flex-col items-center justify-center gap-2", className)}>
      <Loader2 className={cn("animate-spin text-muted-foreground", iconSize)} />
      {text && <p className="text-sm text-muted-foreground">{text}</p>}
    </div>
  );
}

// ==================== 刷新按钮 ====================

interface RefreshButtonProps {
  onClick: () => void;
  loading?: boolean;
  className?: string;
}

export function RefreshButton({ onClick, loading, className }: RefreshButtonProps) {
  return (
    <Button
      variant="outline"
      size="sm"
      onClick={onClick}
      disabled={loading}
      className={className}
    >
      <RefreshCw className={cn("size-4", loading && "animate-spin")} />
      刷新
    </Button>
  );
}

// ==================== 内联加载状态 ====================

interface InlineLoadingProps {
  text?: string;
  className?: string;
}

export function InlineLoading({ text = "加载中...", className }: InlineLoadingProps) {
  return (
    <div className={cn("flex items-center gap-2 text-sm text-muted-foreground", className)}>
      <Loader2 className="size-4 animate-spin" />
      {text}
    </div>
  );
}
