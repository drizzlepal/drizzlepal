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
import {
  Tooltip,
  TooltipContent,
  TooltipTrigger,
} from "@workspace/ui/components/tooltip";
import {
  MoreHorizontal,
  ChevronRight,
  FolderOpen,
  Plus,
  PanelLeftClose,
  PanelLeftOpen,
} from "lucide-react";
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
  collapsible?: boolean;
  collapsed?: boolean;
  defaultCollapsed?: boolean;
  onCollapsedChange?: (collapsed: boolean) => void;
  expandedWidthClassName?: string;
  collapsedWidthClassName?: string;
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
  collapsible = false,
  collapsed,
  defaultCollapsed = false,
  onCollapsedChange,
  expandedWidthClassName = "w-64",
  collapsedWidthClassName = "w-16",
  ...props
}: TreeSidebarProps<T>) {
  const [searchKeyword, setSearchKeyword] = React.useState("");
  const [expandedIds, setExpandedIds] = React.useState<Set<string>>(new Set());
  const [internalCollapsed, setInternalCollapsed] = React.useState(defaultCollapsed);

  const isCollapsed = collapsed ?? internalCollapsed;

  const setCollapsedState = React.useCallback(
    (next: boolean) => {
      if (collapsed === undefined) {
        setInternalCollapsed(next);
      }
      onCollapsedChange?.(next);
    },
    [collapsed, onCollapsedChange],
  );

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

  React.useEffect(() => {
    if (!isCollapsed) return;
    setSearchKeyword("");
  }, [isCollapsed]);

  const renderDefaultNodeContent = (node: TreeNode<T>) => (
    <span className="flex-1 truncate">{node.label}</span>
  );

  const renderCollapsedMarker = (node: TreeNode<T>) => {
    if (node.icon) {
      return <span className="flex h-4 w-4 items-center justify-center shrink-0">{node.icon}</span>;
    }

    if (node.color) {
      return (
        <span
          className="h-3 w-3 rounded-full shrink-0"
          style={{ backgroundColor: node.color }}
        />
      );
    }

    return (
      <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-md bg-muted text-[10px] font-semibold uppercase text-muted-foreground">
        {node.label.slice(0, 1)}
      </span>
    );
  };

  const renderNodeRow = (node: TreeNode<T>, level: number, isExpanded: boolean) => {
    const isSelected = selectedId === node.id;
    const nodeHasChildren = node.children && node.children.length > 0;

    return (
      <div
        className={cn(
          "group flex w-full min-w-0 items-center gap-1 rounded-md px-2 py-1.5 text-sm transition-colors cursor-pointer",
          isSelected ? "bg-accent text-accent-foreground" : "hover:bg-accent/50",
          isCollapsed && "justify-center px-1.5",
        )}
        style={{ paddingLeft: isCollapsed ? undefined : `${level * 16 + 8}px` }}
        onClick={() => onSelect?.(node.id, node)}
      >
        {!isCollapsed ? (
          nodeHasChildren ? (
            <Button
              variant="ghost"
              size="sm"
              className="h-auto w-auto p-0.5 hover:bg-accent"
              onClick={(e) => {
                e.stopPropagation();
                toggleExpand(node.id);
              }}
            >
              {expandIcon && collapseIcon ? (
                isExpanded ? collapseIcon : expandIcon
              ) : (
                <ChevronRight
                  className={cn(
                    "h-3.5 w-3.5 shrink-0 transition-transform",
                    isExpanded && "rotate-90",
                  )}
                />
              )}
            </Button>
          ) : null
        ) : null}
        {renderCollapsedMarker(node)}
        {!isCollapsed && (renderNode ? renderNode(node) : renderDefaultNodeContent(node))}
        {!isCollapsed && showActions && actions && actions.length > 0 && (
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <Button
                variant="ghost"
                size="sm"
                className="h-6 w-6 p-0 opacity-0 group-hover:opacity-100"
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
                  className={cn(action.className, action.destructive && "text-destructive")}
                >
                  {action.icon && <span className="mr-2">{action.icon}</span>}
                  {action.label}
                </DropdownMenuItem>
              ))}
            </DropdownMenuContent>
          </DropdownMenu>
        )}
      </div>
    );
  };

  const renderTreeNode = (node: TreeNode<T>, level: number = 0) => {
    const isExpanded = expandedIds.has(node.id);
    const nodeHasChildren = node.children && node.children.length > 0;

    const row = renderNodeRow(node, level, isExpanded);

    return (
      <div key={node.id} className="w-full">
        {isCollapsed ? (
          <Tooltip>
            <TooltipTrigger asChild>{row}</TooltipTrigger>
            <TooltipContent side="right">{node.label}</TooltipContent>
          </Tooltip>
        ) : (
          row
        )}
        {nodeHasChildren && isExpanded && !isCollapsed && (
          <div className="w-full">
            {node.children!.map((child) => renderTreeNode(child, level + 1))}
          </div>
        )}
      </div>
    );
  };

  return (
    <div
      className={cn(
        "flex h-full shrink-0 flex-col overflow-hidden bg-background transition-[width] duration-300",
        isCollapsed ? collapsedWidthClassName : expandedWidthClassName,
        className,
      )}
      {...props}
    >
      <div className={cn("border-b p-3", isCollapsed && "px-2 py-2") }>
        <div className={cn("flex items-center gap-2", isCollapsed && "justify-center") }>
          {!isCollapsed && (
            <Input
              placeholder={searchPlaceholder}
              value={searchKeyword}
              onChange={(e) => setSearchKeyword(e.target.value)}
              className="h-8"
            />
          )}
          {collapsible && (
            <Button
              variant="ghost"
              size="icon-sm"
              className="shrink-0"
              onClick={() => setCollapsedState(!isCollapsed)}
              aria-label={isCollapsed ? "Expand tree sidebar" : "Collapse tree sidebar"}
            >
              {isCollapsed ? <PanelLeftOpen className="h-4 w-4" /> : <PanelLeftClose className="h-4 w-4" />}
            </Button>
          )}
        </div>
      </div>

      <div className={cn("flex-1 overflow-auto p-2", isCollapsed && "px-1.5")}>
        {loading ? (
          <div className="p-4 text-sm text-muted-foreground">Loading...</div>
        ) : (
          <>
            {showAllOption && (
              isCollapsed ? (
                <Tooltip>
                  <TooltipTrigger asChild>
                    <div
                      className={cn(
                        "group mb-1 flex cursor-pointer items-center justify-center rounded-md px-1.5 py-1.5 text-sm transition-colors",
                        selectedId === null ? "bg-accent text-accent-foreground" : "hover:bg-accent/50",
                      )}
                      onClick={() => onSelect?.(null)}
                    >
                      <FolderOpen className="h-4 w-4 shrink-0" />
                    </div>
                  </TooltipTrigger>
                  <TooltipContent side="right">{allLabel}</TooltipContent>
                </Tooltip>
              ) : (
                <div
                  className={cn(
                    "group mb-1 flex w-full min-w-0 cursor-pointer items-center gap-1 rounded-md px-2 py-1.5 text-sm transition-colors",
                    selectedId === null ? "bg-accent text-accent-foreground" : "hover:bg-accent/50",
                  )}
                  onClick={() => onSelect?.(null)}
                >
                  <FolderOpen className="h-4 w-4 shrink-0" />
                  <span className="flex-1">{allLabel}</span>
                  {onAddTopLevel && (
                    <Button
                      variant="ghost"
                      size="sm"
                      className="h-6 w-6 p-0 opacity-0 group-hover:opacity-100"
                      onClick={(e) => {
                        e.stopPropagation();
                        onAddTopLevel();
                      }}
                    >
                      <Plus className="h-3 w-3" />
                    </Button>
                  )}
                </div>
              )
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
