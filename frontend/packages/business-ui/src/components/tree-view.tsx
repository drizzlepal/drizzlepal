"use client";

import { useCallback, useMemo, useState, type ReactNode } from "react";
import { ChevronRight } from "lucide-react";
import {
  Tree,
  type TreeRenderContext,
  type TreeNode as TreeTreeNode,
} from "@workspace/ui/components/Tree";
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
  renderNode?: (
    node: TreeNode,
    level: number,
    state: { collapsed: boolean; selected: boolean },
  ) => ReactNode;
  className?: string;
  nodeClassName?: string;
  /** @deprecated 基于 Tree 实现后由内部样式控制，不再生效 */
  branchClassName?: string;
  /** External collapse control */
  collapsedIds?: Set<string>;
  onToggle?: (id: string) => void;
  getChildren?: (node: TreeNode) => TreeNode[] | undefined;
}

function collectBranchKeys(
  nodes: TreeNode[],
  childrenOf: (node: TreeNode) => TreeNode[] | undefined,
  keys: Set<string>,
) {
  for (const node of nodes) {
    const children = childrenOf(node);
    if (children?.length) {
      keys.add(node.id);
      collectBranchKeys(children, childrenOf, keys);
    }
  }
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
  getChildren,
}: TreeViewProps) {
  const childrenOf = useMemo(
    () => getChildren || ((node: TreeNode) => node.children),
    [getChildren],
  );

  const treeData = useMemo(() => {
    const convert = (nodes: TreeNode[]): TreeTreeNode<TreeNode>[] =>
      nodes.map((node) => {
        const children = childrenOf(node);
        return {
          key: node.id,
          data: node,
          children: children?.length ? convert(children) : undefined,
        };
      });
    return convert(data);
  }, [data, childrenOf]);

  const branchKeys = useMemo(() => {
    const keys = new Set<string>();
    collectBranchKeys(data, childrenOf, keys);
    return keys;
  }, [data, childrenOf]);

  const isCollapseControlled =
    externalCollapsed !== undefined && externalToggle !== undefined;
  const [internalCollapsed, setInternalCollapsed] = useState<Set<string>>(
    new Set(),
  );
  const collapsedSet = isCollapseControlled
    ? externalCollapsed!
    : internalCollapsed;

  const expandedKeys = useMemo(
    () => [...branchKeys].filter((key) => !collapsedSet.has(key)),
    [branchKeys, collapsedSet],
  );

  const toggleCollapse = useCallback(
    (id: string) => {
      if (isCollapseControlled) {
        externalToggle!(id);
        return;
      }
      setInternalCollapsed((prev) => {
        const next = new Set(prev);
        if (next.has(id)) next.delete(id);
        else next.add(id);
        return next;
      });
    },
    [isCollapseControlled, externalToggle],
  );

  const handleExpandedChange = useCallback(
    (nextKeys: string[]) => {
      const nextCollapsed = new Set(
        [...branchKeys].filter((key) => !nextKeys.includes(key)),
      );
      if (!isCollapseControlled) {
        setInternalCollapsed(nextCollapsed);
        return;
      }
      for (const key of branchKeys) {
        const wasCollapsed = collapsedSet.has(key);
        const nowCollapsed = nextCollapsed.has(key);
        if (wasCollapsed !== nowCollapsed) externalToggle!(key);
      }
    },
    [branchKeys, collapsedSet, isCollapseControlled, externalToggle],
  );

  const isSelectedById = useCallback(
    (id: string) =>
      selectedId !== undefined
        ? selectedId === id
        : (selectedIds ?? []).includes(id),
    [selectedId, selectedIds],
  );

  const handleSelect = useCallback(
    (node: TreeTreeNode<TreeNode>) => {
      const id = node.data!.id;
      if (selectedId !== undefined) {
        onSelect?.(id);
      } else if (selectedIds !== undefined) {
        const current = selectedIds.includes(id);
        onSelectionChange?.(
          current
            ? selectedIds.filter((sid) => sid !== id)
            : [...selectedIds, id],
        );
      }
      if (branchKeys.has(id)) toggleCollapse(id);
    },
    [
      selectedId,
      selectedIds,
      onSelect,
      onSelectionChange,
      branchKeys,
      toggleCollapse,
    ],
  );

  const defaultRenderNode = useCallback(
    (ctx: TreeRenderContext<TreeNode>) => {
      const node = ctx.node.data!;
      const hasChildren = !!childrenOf(node)?.length;
      const collapsed = !ctx.isExpanded;
      const selected = isSelectedById(node.id);
      return (
        <div
          className={cn(
            "ui-tree-item flex items-center gap-1 cursor-pointer py-1 px-2 transition-colors",
            selected &&
              selectedId !== undefined &&
              "bg-accent text-accent-foreground",
            nodeClassName,
          )}
        >
          {hasChildren && (
            <ChevronRight
              className={cn(
                "size-4 shrink-0 text-muted-foreground transition-transform",
                !collapsed && "rotate-90",
              )}
            />
          )}
          {!hasChildren && <span className="inline-block w-4" />}
          <span className="truncate">{node.label || node.id}</span>
        </div>
      );
    },
    [childrenOf, isSelectedById, nodeClassName, selectedId],
  );

  const renderTreeNode = useCallback(
    (ctx: TreeRenderContext<TreeNode>) => {
      const node = ctx.node.data!;
      const collapsed = !ctx.isExpanded;
      const selected = isSelectedById(node.id);
      if (renderNode)
        return renderNode(node, ctx.level, { collapsed, selected });
      return defaultRenderNode(ctx);
    },
    [renderNode, defaultRenderNode, isSelectedById],
  );

  return (
    <Tree
      data={treeData}
      expandedKeys={expandedKeys}
      onExpandedKeysChange={handleExpandedChange}
      selectedKey={selectedId}
      onSelect={renderNode ? undefined : handleSelect}
      renderNode={renderTreeNode}
      className={cn("select-none", className)}
      indent={16}
    />
  );
}
