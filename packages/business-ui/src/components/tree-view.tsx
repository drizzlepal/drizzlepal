"use client";

import { useState, useCallback, type ReactNode } from "react";
import { cn } from "@workspace/ui/lib/utils";

export interface TreeNode {
  id: string;
  label?: string;
  children?: TreeNode[];
}

export interface TreeViewProps {
  data: TreeNode[];
  /** Single selection */
  selectedId?: string;
  onSelect?: (id: string) => void;
  /** Multi selection */
  selectedIds?: string[];
  onSelectionChange?: (ids: string[]) => void;
  /** Custom node renderer */
  renderNode?: (node: TreeNode, level: number, state: { collapsed: boolean; selected: boolean }) => ReactNode;
  className?: string;
  nodeClassName?: string;
  /** Class name for the children container branch */
  branchClassName?: string;
  /** External collapse control */
  collapsedIds?: Set<string>;
  onToggle?: (id: string) => void;
  getChildren?: (node: TreeNode) => TreeNode[] | undefined;
}

export function TreeView({
  data,
  selectedId,
  onSelect,
  selectedIds,
  onSelectionChange,
  className,
  nodeClassName,
  renderNode,
  collapsedIds: externalCollapsed,
  onToggle: externalToggle,
  branchClassName,
  getChildren,
}: TreeViewProps) {
  const [internalCollapsed, setInternalCollapsed] = useState<Set<string>>(new Set());

  const internalToggle = useCallback((id: string) => {
    setInternalCollapsed((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }, []);

  const isCollapseControlled = externalCollapsed !== undefined && externalToggle !== undefined;
  const collapsedSet = isCollapseControlled ? externalCollapsed! : internalCollapsed;
  const toggleCollapse = isCollapseControlled ? externalToggle! : internalToggle;

  const childrenOf = getChildren || ((node: TreeNode) => node.children);

  const isSelected = (id: string) => {
    if (selectedId !== undefined) return selectedId === id;
    if (selectedIds !== undefined) return selectedIds.includes(id);
    return false;
  };

  const handleDefaultClick = (node: TreeNode) => {
    const id = node.id;
    if (selectedId !== undefined) {
      onSelect?.(id);
    } else if (selectedIds !== undefined) {
      const currentSelected = isSelected(id);
      const newIds = currentSelected
        ? selectedIds.filter((sid) => sid !== id)
        : [...selectedIds, id];
      onSelectionChange?.(newIds);
    }
    if (childrenOf(node)?.length) toggleCollapse(id);
  };

  const renderTree = (items: TreeNode[], level: number): ReactNode[] => {
    return items.map((node) => {
      const children = childrenOf(node);
      const hasChildren = children && children.length > 0;
      const collapsed = collapsedSet.has(node.id);
      const selected = isSelected(node.id);

      if (renderNode) {
        return (
          <div key={node.id}>
            {renderNode(node, level, { collapsed, selected })}
            {hasChildren && !collapsed && (
              <div className={branchClassName}>
                {renderTree(children!, level + 1)}
              </div>
            )}
          </div>
        );
      }

      return (
        <div key={node.id}>
          <div
            data-testid="tree-view-node"
            className={cn(
              "flex items-center gap-1 cursor-pointer py-1 px-2 text-sm rounded-sm transition-colors",
              selected && (selectedId !== undefined ? "bg-accent text-accent-foreground" : ""),
              nodeClassName,
            )}
            style={level > 0 ? { paddingLeft: `${level * 16}px` } : undefined}
            onClick={() => handleDefaultClick(node)}
          >
            {hasChildren && (
              <span
                className={cn(
                  "inline-block w-4 text-center transition-transform text-muted-foreground",
                  !collapsed && "rotate-90",
                )}
              >
                ▶
              </span>
            )}
            {!hasChildren && <span className="inline-block w-4" />}
            <span className="truncate">{node.label || node.id}</span>
          </div>
          {hasChildren && !collapsed && (
            <div className={branchClassName}>
              {renderTree(children!, level + 1)}
            </div>
          )}
        </div>
      );
    });
  };

  return (
    <div className={cn("select-none", className)} data-testid="tree-view">
      {renderTree(data, 0)}
    </div>
  );
}
