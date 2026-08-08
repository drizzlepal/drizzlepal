"use client";

import * as React from "react";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { Pagination } from "@workspace/ui/components/pagination";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { Button } from "@workspace/ui/components/button";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { RotateCw, Inbox } from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";

/**
 * Column definition for DataTable
 */
export interface DataTableColumn<T> {
  /** Unique key for the column */
  key: string;
  /** Column header text */
  header: string;
  /** Column width (e.g., "w-40", "w-30") */
  width?: string;
  /** Custom render function for cell content */
  render?: (item: T) => React.ReactNode;
}

export interface DataTableProps<
  T extends { id: string },
> extends React.HTMLAttributes<HTMLDivElement> {
  /** Table title */
  title?: string;
  /** Description text */
  description?: string;

  // Data
  /** Data items */
  data: T[];
  /** Loading state */
  loading?: boolean;
  /** Total count */
  total: number;

  // Pagination
  /** Current page (1-indexed) */
  page: number;
  /** Items per page */
  pageSize: number;
  /** Page change callback */
  onPageChange: (page: number) => void;
  /** Page size change callback */
  onPageSizeChange?: (pageSize: number) => void;

  // Toolbar
  /** Actions area (e.g., create button) */
  actions?: React.ReactNode;
  /** Filters area (search, filters, etc.) */
  filters?: React.ReactNode;
  /** Show pagination (default: true) */
  showPagination?: boolean;
  /** Refresh callback */
  onRefresh?: () => void;

  // Columns
  /** Column definitions */
  columns: DataTableColumn<T>[];

  // Actions
  /** Row actions as ReactNode (if omitted, no actions column) */
  rowActions?: (item: T) => React.ReactNode;

  // Selection
  /** Callback when selection changes */
  onSelectionChange?: (selectedItems: T[]) => void;
  /** Initial selected items */
  selectedItems?: T[];

  // Custom renders
  /** Custom empty state */
  emptyContent?: React.ReactNode;
  /** Custom loading state */
  loadingContent?: React.ReactNode;
}

/**
 * Generic DataTable component with pagination
 */
export function DataTable<T extends { id: string }>({
  className,
  title,
  description,
  data,
  loading = false,
  total,
  page,
  pageSize,
  onPageChange,
  onPageSizeChange,
  actions,
  filters,
  showPagination = true,
  onRefresh,
  columns,
  rowActions,
  emptyContent,
  loadingContent,
  onSelectionChange,
  selectedItems = [],
  ...props
}: DataTableProps<T>) {
  const showActions = rowActions !== undefined;
  const showSelection = onSelectionChange !== undefined;
  const [internalSelected, setInternalSelected] =
    React.useState<T[]>(selectedItems);

  // Use selectedItems prop as the source of truth when provided
  const selected = selectedItems.length > 0 ? selectedItems : internalSelected;

  // Sync internal state when selectedItems prop changes from parent
  React.useEffect(() => {
    if (selectedItems.length > 0) {
      setInternalSelected(selectedItems);
    }
  }, [selectedItems]);

  const handleSelectAll = (checked: boolean) => {
    const newSelected = checked ? data : [];
    setInternalSelected(newSelected);
    onSelectionChange?.(newSelected);
  };

  const handleSelectOne = (item: T, checked: boolean) => {
    const newSelected = checked
      ? [...internalSelected, item]
      : internalSelected.filter((s) => s.id !== item.id);
    setInternalSelected(newSelected);
    onSelectionChange?.(newSelected);
  };

  const isAllSelected = data.length > 0 && selected.length === data.length;
  const isIndeterminate = selected.length > 0 && selected.length < data.length;

  return (
    <div className={cn("flex h-full flex-col overflow-hidden", className)} {...props}>
      {/* Header */}
      {(title || description) && (
        <div className="shrink-0 mb-4">
          {title && <h1 className="mb-2 text-[1.75rem] font-semibold tracking-[-0.03em]">{title}</h1>}
          {description && <p className="text-sm leading-6 text-muted-foreground">{description}</p>}
        </div>
      )}

      {/* Filters */}
      {filters && (
        <div className="shrink-0 flex flex-wrap items-center gap-3 rounded-[var(--neu-radius)] border border-white/60 bg-white/40 p-3 backdrop-blur-xl dark:border-white/8 dark:bg-white/4">{filters}</div>
      )}

      {/* Actions + Pagination */}
      <div className="my-4 flex w-full shrink-0 flex-wrap items-center justify-between gap-3 rounded-[var(--neu-radius)] border border-white/60 bg-white/42 p-3 shadow-[0_0.75rem_1.875rem_rgba(15,23,42,0.06)] backdrop-blur-xl dark:border-white/8 dark:bg-white/4 dark:shadow-[0_1.125rem_2.125rem_rgba(0,0,0,0.28)]">
        <div className="flex flex-wrap items-center justify-between gap-3">
          {showPagination && (
            <Pagination
              total={total}
              page={page}
              pageSize={pageSize}
              onPageChange={onPageChange}
              onPageSizeChange={onPageSizeChange}
            />
          )}
          {onRefresh && (
            <Button variant="outline" size="sm" onClick={onRefresh}>
              <RotateCw className="h-4 w-4 mr-1" />
              刷新
            </Button>
          )}</div>
        <div className="flex items-center gap-2">
          {actions}
        </div>
      </div>

      {/* Table */}
      <div className="flex-1 overflow-auto">
        <Table>
          <TableHeader>
            <TableRow>
              {showSelection && (
                <TableHead className="w-12">
                  <Checkbox
                    checked={isIndeterminate ? "indeterminate" : isAllSelected}
                    onCheckedChange={handleSelectAll}
                    aria-label="全选"
                  />
                </TableHead>
              )}
              {columns.map((column) => (
                <TableHead key={column.key} className={column.width}>
                  {column.header}
                </TableHead>
              ))}
              {showActions && <TableHead className="w-20">操作</TableHead>}
            </TableRow>
          </TableHeader>
          <TableBody>
            {loading ? (
              <TableRow>
                <TableCell
                  colSpan={
                    columns.length +
                    (showActions ? 1 : 0) +
                    (showSelection ? 1 : 0)
                  }
                  className="h-64 text-center text-muted-foreground"
                >
                  {loadingContent || "加载中..."}
                </TableCell>
              </TableRow>
            ) : data.length === 0 ? (
              <TableRow>
                <TableCell
                  colSpan={
                    columns.length +
                    (showActions ? 1 : 0) +
                    (showSelection ? 1 : 0)
                  }
                  className="p-0"
                >
                  {emptyContent || (
                    <EmptyState
                      icon={<Inbox className="text-muted-foreground" />}
                      title="暂无数据"
                      description="当前没有可展示的数据，试试调整筛选条件或刷新。"
                    />
                  )}
                </TableCell>
              </TableRow>
            ) : (
              data.map((item) => {
                const isSelected = selected.some((s) => s.id === item.id);
                return (
                  <TableRow key={item.id}>
                    {showSelection && (
                      <TableCell className="w-12">
                        <Checkbox
                          checked={isSelected}
                          onCheckedChange={(checked) =>
                            handleSelectOne(item, !!checked)
                          }
                          aria-label={`选择 ${item.id}`}
                        />
                      </TableCell>
                    )}
                    {columns.map((column) => (
                      <TableCell
                        key={column.key}
                        className={cn(
                          column.key === "name" || column.key === "title"
                            ? "font-medium"
                            : "",
                        )}
                      >
                        {column.render
                          ? column.render(item)
                          : String(item[column.key as keyof T] ?? "")}
                      </TableCell>
                    ))}
                    {showActions && <TableCell>{rowActions(item)}</TableCell>}
                  </TableRow>
                );
              })
            )}
          </TableBody>
        </Table>
      </div>
    </div>
  );
}
