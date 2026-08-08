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
import { Checkbox } from "@workspace/ui/components/checkbox";
import { Input } from "@workspace/ui/components/input";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { ChevronRight, Search, Inbox } from "lucide-react";

import { cn } from "@workspace/ui/lib/utils";

/**
 * Column definition for DataTree
 */
export interface DataTreeColumn<T> {
  /** Unique key for the column */
  key: string;
  /** Column header text */
  header: string;
  /** Column width (e.g., "w-40", "w-30") */
  width?: string;
  /** Custom render function for cell content */
  render?: (item: T, node: TreeDataNode<T>) => React.ReactNode;
}

/**
 * Tree data node - supports both nested and flat structures
 */
export interface TreeDataNode<T = unknown> {
  /** Unique identifier for the node */
  id: string;
  /** Parent ID for flat structure (null for root) */
  parentId?: string | null;
  /** Child nodes (for nested structure) */
  children?: TreeDataNode<T>[];
  /** Whether the node is disabled */
  disabled?: boolean;
  /** Additional data */
  data?: T;
  /** Display label */
  label?: string;
  /** Extra properties */
  [key: string]: unknown;
}

export interface DataTreeProps<
  T extends { id: string },
> extends React.HTMLAttributes<HTMLDivElement> {
  /** Table title */
  title?: string;
  /** Description text */
  description?: string;

  // Data
  /** Tree data (nested or flat structure) */
  data: TreeDataNode<Omit<T, "children" | "parentId">>[];
  /** Whether the data is in flat format (with parentId) */
  flatData?: boolean;
  /** Loading state */
  loading?: boolean;

  // Selection
  /** Currently selected node IDs (controlled) */
  selectedIds?: string[];
  /** Callback when selection changes */
  onSelectionChange?: (ids: string[], items: TreeDataNode[]) => void;

  // Expand
  /** Initially expanded node IDs */
  defaultExpandedIds?: string[];
  /** Callback when expand state changes */
  onExpandChange?: (ids: string[]) => void;

  // Search
  /** Enable search functionality */
  searchable?: boolean;
  /** Search placeholder text */
  searchPlaceholder?: string;
  /** Callback when search query changes */
  onSearchChange?: (query: string) => void;

  // Columns
  /** Column definitions */
  columns: DataTreeColumn<T>[];

  // Actions
  /** Row actions as ReactNode (if omitted, no actions column) */
  rowActions?: (item: T, node: TreeDataNode<T>) => React.ReactNode;

  // Custom renders
  /** Custom empty state */
  emptyContent?: React.ReactNode;
  /** Custom loading state */
  loadingContent?: React.ReactNode;
}

/**
 * Convert flat data (with parentId) to nested tree structure
 */
function convertFlatToTree<T extends { id: string }>(
  flatData: TreeDataNode<Omit<T, "children" | "parentId">>[],
): TreeDataNode<Omit<T, "children" | "parentId">>[] {
  const nodeMap = new Map<
    string,
    TreeDataNode<Omit<T, "children" | "parentId">>
  >();
  const roots: TreeDataNode<Omit<T, "children" | "parentId">>[] = [];

  // First pass: create map of all nodes
  flatData.forEach((node) => {
    nodeMap.set(node.id, { ...node, children: node.children || [] });
  });

  // Second pass: build tree
  flatData.forEach((node) => {
    const currentNode = nodeMap.get(node.id)!;
    if (node.parentId && nodeMap.has(node.parentId)) {
      const parent = nodeMap.get(node.parentId)!;
      parent.children = parent.children || [];
      parent.children.push(currentNode);
    } else {
      roots.push(currentNode);
    }
  });

  return roots;
}

/**
 * Get all visible nodes (flattened for rendering)
 */
function getVisibleNodes<T extends { id: string }>(
  nodes: TreeDataNode<Omit<T, "children" | "parentId">>[],
  expandedIds: Set<string>,
  searchQuery: string,
): Array<{
  node: TreeDataNode<Omit<T, "children" | "parentId">>;
  level: number;
  hasChildren: boolean;
  isExpanded: boolean;
  isVisible: boolean;
}> {
  const result: Array<{
    node: TreeDataNode<Omit<T, "children" | "parentId">>;
    level: number;
    hasChildren: boolean;
    isExpanded: boolean;
    isVisible: boolean;
  }> = [];

  function traverse(
    nodes: TreeDataNode<Omit<T, "children" | "parentId">>[],
    level: number,
  ) {
    nodes.forEach((node) => {
      const hasChildren = !!(node.children && node.children.length > 0);
      const isExpanded = expandedIds.has(node.id);

      // check if node or any descendant matches
      let isVisible = true;
      let hasMatchingDescendant = false;

      if (searchQuery) {
        const query = searchQuery.toLowerCase();
        const label = (node.label || String(node.id)).toLowerCase();

        if (label.includes(query)) {
          isVisible = true;
        } else {
          // Check if any descendant matches
          function checkDescendants(nodes: TreeDataNode[]): boolean {
            for (const n of nodes) {
              const nLabel = (n.label || String(n.id)).toLowerCase();
              if (nLabel.includes(query)) {
                return true;
              }
              if (n.children && checkDescendants(n.children)) {
                return true;
              }
            }
            return false;
          }
          hasMatchingDescendant = node.children
            ? checkDescendants(node.children)
            : false;
          isVisible = hasMatchingDescendant;
        }
      }

      result.push({
        node,
        level,
        hasChildren,
        isExpanded,
        isVisible,
      });

      if (hasChildren) {
        // Auto-expand on search
        if (searchQuery && (isVisible || hasMatchingDescendant)) {
          traverse(node.children!, level + 1);
        } else if (isExpanded) {
          traverse(node.children!, level + 1);
        }
      }
    });
  }

  traverse(nodes, 0);
  return result;
}

/**
 * Generic DataTree component with tree structure, selection, and search
 */
export function DataTree<T extends { id: string }>({
  className,
  title,
  description,
  data,
  flatData = false,
  loading = false,
  selectedIds = [],
  onSelectionChange,
  defaultExpandedIds = [],
  onExpandChange,
  searchable = false,
  searchPlaceholder = "搜索...",
  onSearchChange,
  columns,
  rowActions,
  emptyContent,
  loadingContent,
  ...props
}: DataTreeProps<T>) {
  const [internalSelected, setInternalSelected] =
    React.useState<string[]>(selectedIds);
  const [expandedIds, setExpandedIds] = React.useState<Set<string>>(
    new Set(defaultExpandedIds),
  );
  const [searchQuery, setSearchQuery] = React.useState("");

  // Convert flat data to nested if needed
  const treeData = React.useMemo(() => {
    if (flatData) {
      return convertFlatToTree(data);
    }
    return data as TreeDataNode<Omit<T, "children" | "parentId">>[];
  }, [data, flatData]);

  // Use selectedIds prop as the source of truth when provided
  const selected = selectedIds.length > 0 ? selectedIds : internalSelected;

  // Sync internal state when selectedIds prop changes from parent
  React.useEffect(() => {
    if (selectedIds.length > 0) {
      setInternalSelected(selectedIds);
    }
  }, [selectedIds]);

  // Get visible nodes
  const visibleNodes = React.useMemo(() => {
    return getVisibleNodes(treeData, expandedIds, searchQuery);
  }, [treeData, expandedIds, searchQuery]);

  // Filter visible nodes based on search
  const displayNodes = React.useMemo(() => {
    if (!searchQuery) {
      return visibleNodes;
    }
    return visibleNodes.filter((n) => n.isVisible);
  }, [visibleNodes, searchQuery]);

  // Get all selectable nodes (visible non-disabled leaf nodes)
  const selectableNodes = React.useMemo(() => {
    return displayNodes.filter(
      (n) => !n.node.disabled && n.hasChildren === false,
    );
  }, [displayNodes]);

  const showActions = rowActions !== undefined;
  const showSelection = onSelectionChange !== undefined;

  const handleExpand = (nodeId: string) => {
    setExpandedIds((prev) => {
      const newIds = new Set(prev);
      if (newIds.has(nodeId)) {
        newIds.delete(nodeId);
      } else {
        newIds.add(nodeId);
      }
      onExpandChange?.(Array.from(newIds));
      return newIds;
    });
  };

  const handleSelectOne = (nodeId: string, checked: boolean) => {
    const newIds = checked
      ? [...internalSelected, nodeId]
      : internalSelected.filter((id) => id !== nodeId);
    setInternalSelected(newIds);

    // Get selected nodes
    const selectedNodes = displayNodes
      .filter((n) => newIds.includes(n.node.id))
      .map((n) => n.node);
    onSelectionChange?.(newIds, selectedNodes);
  };

  const handleSelectAll = (checked: boolean) => {
    if (checked) {
      const allIds = selectableNodes.map((n) => n.node.id);
      setInternalSelected(allIds);
      const selectedNodes = selectableNodes.map((n) => n.node);
      onSelectionChange?.(allIds, selectedNodes);
    } else {
      setInternalSelected([]);
      onSelectionChange?.([], []);
    }
  };

  const handleSearch = (e: React.ChangeEvent<HTMLInputElement>) => {
    const query = e.target.value;
    setSearchQuery(query);
    onSearchChange?.(query);
  };

  const isAllSelected =
    selectableNodes.length > 0 &&
    selectableNodes.every((n) => selected.includes(n.node.id));
  const isIndeterminate =
    selected.length > 0 &&
    !isAllSelected &&
    selectableNodes.some((n) => selected.includes(n.node.id));

  return (
    <div className={cn("space-y-4", className)} {...props}>
      {/* Header */}
      {(title || description) && (
        <div className="mb-6">
          {title && <h1 className="text-3xl font-bold mb-2">{title}</h1>}
          {description && (
            <p className="text-muted-foreground">{description}</p>
          )}
        </div>
      )}

      {/* Search */}
      {searchable && (
        <div className="flex items-center gap-2">
          <div className="relative flex-1 max-w-sm">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              type="search"
              placeholder={searchPlaceholder}
              value={searchQuery}
              onChange={handleSearch}
              className="pl-9"
            />
          </div>
        </div>
      )}

      {/* Table */}
      <div className="rounded-md border">
        <Table>
          <TableHeader>
            <TableRow>
              {showSelection && (
                <TableHead className="w-12">
                  <Checkbox
                    checked={isIndeterminate ? "indeterminate" : isAllSelected}
                    onCheckedChange={handleSelectAll}
                    aria-label="全选"
                    disabled={selectableNodes.length === 0}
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
            ) : displayNodes.length === 0 ? (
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
              displayNodes.map((item) => {
                const isSelected = selected.includes(item.node.id);
                const isDisabled = item.node.disabled;

                return (
                  <TableRow key={item.node.id}>
                    {showSelection && (
                      <TableCell className="w-12">
                        {item.hasChildren ? (
                          <button
                            onClick={() => handleExpand(item.node.id)}
                            className="flex items-center justify-center w-full h-full"
                          >
                            <ChevronRight
                              className={cn(
                                "h-4 w-4 shrink-0 transition-transform duration-200",
                                item.isExpanded && "rotate-90",
                              )}
                            />
                          </button>
                        ) : (
                          <Checkbox
                            checked={isSelected}
                            disabled={isDisabled}
                            onCheckedChange={(checked) =>
                              handleSelectOne(item.node.id, !!checked)
                            }
                            aria-label={`选择 ${item.node.id}`}
                          />
                        )}
                      </TableCell>
                    )}
                    {columns.map((column) => {
                      const cellData = item.node.data as T | undefined;
                      return (
                        <TableCell
                          key={column.key}
                          className={cn(
                            column.key === "label" ? "font-medium" : "",
                          )}
                          style={{
                            paddingLeft: `${item.level * 24 + 24}px`,
                          }}
                        >
                          {column.render
                            ? column.render(
                                cellData as T,
                                item.node as TreeDataNode<T>,
                              )
                            : String(
                                (item.node as Record<string, unknown>)[
                                  column.key
                                ] ?? "",
                              )}
                        </TableCell>
                      );
                    })}
                    {showActions && (
                      <TableCell>
                        {rowActions &&
                          rowActions(
                            item.node.data as T,
                            item.node as TreeDataNode<T>,
                          )}
                      </TableCell>
                    )}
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
