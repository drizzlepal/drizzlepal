import * as React from "react";
import { Button } from "@workspace/ui/components/button";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import {
  ChevronLeft,
  ChevronRight,
  ChevronsLeft,
  ChevronsRight,
} from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";

export interface PaginationProps extends React.HTMLAttributes<HTMLDivElement> {
  /**
   * Total number of items
   */
  total: number;
  /**
   * Current page number (1-indexed)
   */
  page: number;
  /**
   * Number of items per page
   */
  pageSize: number;
  /**
   * Available page size options
   */
  pageSizeOptions?: number[];
  /**
   * Callback when page changes
   */
  onPageChange: (page: number) => void;
  /**
   * Callback when page size changes
   */
  onPageSizeChange?: (pageSize: number) => void;
  /**
   * Text for items count (default: "条记录")
   */
  itemsText?: string;
  /**
   * Show page size selector
   */
  showPageSize?: boolean;
}

export function Pagination({
  className,
  total,
  page,
  pageSize,
  pageSizeOptions = [10, 20, 50, 100],
  onPageChange,
  onPageSizeChange,
  itemsText = "条记录",
  showPageSize = true,
  ...props
}: PaginationProps) {
  const totalPages = Math.ceil(total / pageSize);
  const startItem = (page - 1) * pageSize + 1;
  const endItem = Math.min(page * pageSize, total);

  const canGoPrev = page > 1;
  const canGoNext = page < totalPages;

  return (
    <div
      className={cn(
        "flex flex-wrap items-center gap-4 rounded-full border border-white/70 bg-white/62 px-3 py-2 shadow-[0_14px_32px_rgba(15,23,42,0.08)] backdrop-blur-xl dark:border-white/10 dark:bg-white/5 dark:shadow-[0_16px_36px_rgba(0,0,0,0.3)]",
        className,
      )}
      {...props}
    >
      <div className="flex items-center gap-2 text-sm text-muted-foreground">
        {showPageSize && (
          <>
            <span>每页</span>
            <Select
              value={String(pageSize)}
              onValueChange={(value) => onPageSizeChange?.(Number(value))}
            >
              <SelectTrigger className="h-(--control-h-sm) w-16">
                <SelectValue />
              </SelectTrigger>
              <SelectContent side="top">
                {pageSizeOptions.map((size) => (
                  <SelectItem key={size} value={String(size)}>
                    {size}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <span>条</span>
          </>
        )}
        <span className="text-foreground">
          {startItem}-{endItem}
        </span>
        <span>
          / 共 {total} {itemsText}
        </span>
      </div>

      <div className="flex items-center gap-1 rounded-full bg-white/54 p-1 shadow-[inset_0_1px_0_rgba(255,255,255,0.72)] dark:bg-white/6">
        <Button
          variant="outline"
          size="sm"
          className="h-(--control-h-sm) w-(--control-h-sm) p-0"
          onClick={() => onPageChange(1)}
          disabled={!canGoPrev}
        >
          <ChevronsLeft className="h-4 w-4" />
        </Button>
        <Button
          variant="outline"
          size="sm"
          className="h-(--control-h-sm) w-(--control-h-sm) p-0"
          onClick={() => onPageChange(page - 1)}
          disabled={!canGoPrev}
        >
          <ChevronLeft className="h-4 w-4" />
        </Button>

        <div className="flex items-center gap-1 mx-2">
          <span className="text-sm text-muted-foreground">第</span>
          <Select
            value={String(page)}
            onValueChange={(value) => onPageChange(Number(value))}
          >
            <SelectTrigger className="h-(--control-h-sm) w-14">
              <SelectValue />
            </SelectTrigger>
            <SelectContent side="top">
              {Array.from({ length: totalPages }, (_, i) => i + 1).map((p) => (
                <SelectItem key={p} value={String(p)}>
                  {p}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          <span className="text-sm text-muted-foreground">
            / {totalPages} 页
          </span>
        </div>

        <Button
          variant="outline"
          size="sm"
          className="h-(--control-h-sm) w-(--control-h-sm) p-0"
          onClick={() => onPageChange(page + 1)}
          disabled={!canGoNext}
        >
          <ChevronRight className="h-4 w-4" />
        </Button>
        <Button
          variant="outline"
          size="sm"
          className="h-(--control-h-sm) w-(--control-h-sm) p-0"
          onClick={() => onPageChange(totalPages)}
          disabled={!canGoNext}
        >
          <ChevronsRight className="h-4 w-4" />
        </Button>
      </div>
    </div>
  );
}
