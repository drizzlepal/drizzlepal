"use client";

import * as React from "react";
import { Input } from "@workspace/ui/components/input";
import { Button } from "@workspace/ui/components/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@workspace/ui/components/dropdown-menu";
import { MoreHorizontal, ChevronRight, FolderOpen, Plus } from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";

export interface TreeNode<T = unknown> {
  id: string;
  label: string;
  children?: TreeNode<T>[];
  icon?: React.ReactNode;
  color?: string;
  data?: T;
}

export interface FlatNode<T = unknown> {
  id: string;
  name: string;
  parentId?: string;
  color?: string;
  data?: T;
}

export interface TreeAction<T = unknown> {
  id: string;
  label: string;
  icon?: React.ReactNode;
  onClick: (node: TreeNode<T>) => void;
  className?: string;
  destructive?: boolean;
}

export interface TreeSidebarProps<T = unknown> extends Omit<
  React.HTMLAttributes<HTMLDivElement>,
  "onSelect"
> {
  data: TreeNode<T>[] | FlatNode<T>[];
  selectedId?: string | null;
  onSelect?: (id: string | null, node?: TreeNode<T>) => void;
  actions?: TreeAction<T>[];
  renderNode?: (node: TreeNode<T>) => React.ReactNode;
  showAllOption?: boolean;
  allLabel?: string;
  onAddTopLevel?: () => void;
  searchPlaceholder?: string;
  showActions?: boolean;
  expandIcon?: React.ReactNode;
  collapseIcon?: React.ReactNode;
  isTreeData?: boolean;
  getLabel?: (node: FlatNode<T>) => string;
  loading?: boolean;
  emptyMessage?: React.ReactNode;
  noResultsMessage?: React.ReactNode;
}

export function buildTree<T>(
  flatNodes: FlatNode<T>[],
  getLabel: (node: FlatNode<T>) => string = (n) => n.name,
): TreeNode<T>[] {
  const nodeMap = new Map<string, TreeNode<T>>();
  const roots: TreeNode<T>[] = [];

  for (const flat of flatNodes) {
    nodeMap.set(flat.id, {
      id: flat.id,
      label: getLabel(flat),
      color: flat.color,
      data: flat.data,
      children: [],
    });
  }

  for (const flat of flatNodes) {
    const node = nodeMap.get(flat.id)!;
    if (flat.parentId && nodeMap.has(flat.parentId)) {
      const parent = nodeMap.get(flat.parentId)!;
      parent.children = parent.children || [];
      parent.children.push(node);
    } else {
      roots.push(node);
    }
  }

  return roots;
}

export function TreeSidebar<T = unknown>({
  className,
  data,
  selectedId,
  onSelect,
  actions,
  renderNode,
  showAllOption = true,
  allLabel = "All Items",
  onAddTopLevel,
  searchPlaceholder = "Search...",
  showActions = true,
  expandIcon,
  collapseIcon,
  isTreeData = false,
  getLabel = (n) => n.name,
  loading = false,
  emptyMessage = "No items",
  noResultsMessage = "No results found",
  ...props
}: TreeSidebarProps<T>) {
  const [searchKeyword, setSearchKeyword] = React.useState("");
  const [expandedIds, setExpandedIds] = React.useState<Set<string>>(new Set());

  const treeData = React.useMemo(() => {
    if (isTreeData) {
      return data as TreeNode<T>[];
    }
    return buildTree(data as FlatNode<T>[], getLabel);
  }, [data, isTreeData, getLabel]);

  const flatData = React.useMemo(() => {
    const result: FlatNode<T>[] = [];
    const traverse = (treeNodes: TreeNode<T>[]) => {
      for (const node of treeNodes) {
        result.push({
          id: node.id,
          name: node.label,
          color: node.color,
          data: node.data,
        });
        if (node.children) {
          traverse(node.children);
        }
      }
    };
    traverse(treeData);
    return result;
  }, [treeData]);

  const filteredData = React.useMemo(() => {
    if (!searchKeyword) return null;
    const keyword = searchKeyword.toLowerCase();
    return flatData.filter((n) => n.name.toLowerCase().includes(keyword));
  }, [flatData, searchKeyword]);

  const searchExpandedIds = React.useMemo(() => {
    if (!filteredData || filteredData.length === 0) return new Set<string>();
    const ids = new Set<string>();
    const findParent = (catId: string) => {
      const cat = flatData.find((c) => c.id === catId);
      if (cat?.parentId) {
        ids.add(cat.parentId);
        findParent(cat.parentId);
      }
    };
    filteredData.forEach((cat) => {
      ids.add(cat.id);
      findParent(cat.id);
    });
    return ids;
  }, [filteredData, flatData]);

  const toggleExpand = (nodeId: string) => {
    setExpandedIds((prev) => {
      const next = new Set(prev);
      if (next.has(nodeId)) {
        next.delete(nodeId);
      } else {
        next.add(nodeId);
      }
      return next;
    });
  };

  React.useEffect(() => {
    if (searchKeyword && filteredData && filteredData.length > 0) {
      setExpandedIds(searchExpandedIds);
    }
  }, [searchKeyword, filteredData, searchExpandedIds]);

  const renderDefaultNodeContent = (node: TreeNode<T>) => (
    <span className="flex-1 truncate">{node.label}</span>
  );

  const renderTreeNode = (node: TreeNode<T>, level: number = 0) => {
    const isExpanded = expandedIds.has(node.id);
    const isSelected = selectedId === node.id;
    const nodeHasChildren = node.children && node.children.length > 0;

    return (
      <div key={node.id}>
        <div
          className={cn(
            "group flex items-center gap-1 px-2 py-1.5 rounded-md cursor-pointer text-sm transition-colors",
            isSelected
              ? "bg-accent text-accent-foreground"
              : "hover:bg-accent/50",
          )}
          style={{ paddingLeft: `${level * 16 + 8}px` }}
          onClick={() => onSelect?.(node.id, node)}
        >
          {nodeHasChildren ? (
            <Button
              variant="ghost"
              size="sm"
              className="p-0.5 h-auto w-auto hover:bg-accent"
              onClick={(e) => {
                e.stopPropagation();
                toggleExpand(node.id);
              }}
            >
              {expandIcon && collapseIcon ? (
                isExpanded ? (
                  collapseIcon
                ) : (
                  expandIcon
                )
              ) : (
                <ChevronRight
                  className={cn(
                    "h-3.5 w-3.5 shrink-0 transition-transform",
                    isExpanded && "rotate-90",
                  )}
                />
              )}
            </Button>
          ) : (
            <span className="w-4" />
          )}
          {node.color && (
            <span
              className="h-3 w-3 rounded-full shrink-0"
              style={{ backgroundColor: node.color }}
            />
          )}
          {renderNode ? renderNode(node) : renderDefaultNodeContent(node)}
          {showActions && actions && actions.length > 0 && (
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button
                  variant="ghost"
                  size="sm"
                  className="opacity-0 group-hover:opacity-100 h-6 w-6 p-0"
                  onClick={(e) => e.stopPropagation()}
                >
                  <MoreHorizontal className="h-3 w-3" />
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end">
                {actions.map((action) => (
                  <DropdownMenuItem
                    key={action.id}
                    onClick={() => action.onClick(node)}
                    className={cn(
                      action.className,
                      action.destructive && "text-destructive",
                    )}
                  >
                    {action.icon && <span className="mr-2">{action.icon}</span>}
                    {action.label}
                  </DropdownMenuItem>
                ))}
              </DropdownMenuContent>
            </DropdownMenu>
          )}
        </div>
        {nodeHasChildren && isExpanded && (
          <div>
            {node.children!.map((child) => renderTreeNode(child, level + 1))}
          </div>
        )}
      </div>
    );
  };

  return (
    <div className={cn("h-full flex flex-col", className)} {...props}>
      <div className="p-3 border-b">
        <Input
          placeholder={searchPlaceholder}
          value={searchKeyword}
          onChange={(e) => setSearchKeyword(e.target.value)}
          className="h-8"
        />
      </div>

      <div className="flex-1 overflow-auto p-2">
        {loading ? (
          <div className="p-4 text-sm text-muted-foreground">Loading...</div>
        ) : (
          <>
            {showAllOption && (
              <div
                className={cn(
                  "group flex items-center gap-1 px-2 py-1.5 rounded-md cursor-pointer text-sm transition-colors mb-1",
                  selectedId === null
                    ? "bg-accent text-accent-foreground"
                    : "hover:bg-accent/50",
                )}
                onClick={() => onSelect?.(null)}
              >
                <FolderOpen className="h-4 w-4 shrink-0" />
                <span className="flex-1">{allLabel}</span>
                {onAddTopLevel && (
                  <Button
                    variant="ghost"
                    size="sm"
                    className="opacity-0 group-hover:opacity-100 h-6 w-6 p-0"
                    onClick={(e) => {
                      e.stopPropagation();
                      onAddTopLevel();
                    }}
                  >
                    <Plus className="h-3 w-3" />
                  </Button>
                )}
              </div>
            )}
            {flatData.length === 0 ? (
              <div className="p-4 text-sm text-muted-foreground">
                {emptyMessage}
              </div>
            ) : searchKeyword && filteredData && filteredData.length === 0 ? (
              <div className="p-4 text-sm text-muted-foreground text-center">
                {noResultsMessage}
              </div>
            ) : (
              treeData.map((node) => renderTreeNode(node))
            )}
          </>
        )}
      </div>
    </div>
  );
}
