import * as React from "react";
import { ChevronDown, ChevronRight, Search } from "lucide-react";

import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@workspace/ui/components/popover";
import {
  Tree,
  type TreeRenderContext,
  type TreeNode as TreeTreeNode,
} from "@workspace/ui/components/Tree";

export interface TreeNode {
  id: string;
  label?: string;
  children?: TreeNode[];
}

export interface TreeSelectProps {
  /** Tree data */
  data: TreeNode[];
  /** Selected node ID (controlled) */
  value?: string;
  /** Callback when value changes */
  onValueChange?: (value: string | undefined) => void;
  /** Placeholder text when no value is selected */
  placeholder?: string;
  /** Whether the component is disabled */
  disabled?: boolean;
  /** Function to determine if a node is selectable. If false, clicking expands instead of selecting */
  selectable?: (node: TreeNode) => boolean;
  /** Expand tree nodes down to this depth on open */
  defaultExpandLevel?: number;
  /** Whether to show the filter input */
  searchable?: boolean;
  /** Placeholder for the filter input */
  searchPlaceholder?: string;
  /** Class name for the trigger button */
  triggerClassName?: string;
  /** Class name applied to each tree node row */
  nodeClassName?: string;
  /** Class name for the tree container */
  className?: string;
  /** Custom node renderer */
  renderNode?: (node: TreeNode, level: number, state: { collapsed: boolean; selected: boolean }) => React.ReactNode;
}

/**
 * Filter nodes by query: keep matched nodes (with their full subtree) and the
 * ancestors of matches, so a matched category also reveals its tags.
 */
function filterTreeNodes(nodes: TreeNode[], query: string): TreeNode[] {
  const keyword = query.trim().toLowerCase();
  if (!keyword) return nodes;

  const matched = new Set<string>();
  const ancestors = new Set<string>();
  const scan = (list: TreeNode[], path: string[]) => {
    for (const node of list) {
      const label = (node.label ?? node.id).toLowerCase();
      if (label.includes(keyword)) {
        matched.add(node.id);
        for (const id of path) ancestors.add(id);
      }
      if (node.children) scan(node.children, [...path, node.id]);
    }
  };
  scan(nodes, []);

  const build = (list: TreeNode[], insideMatch: boolean): TreeNode[] => {
    const result: TreeNode[] = [];
    for (const node of list) {
      const isMatched = matched.has(node.id);
      const keep = insideMatch || isMatched || ancestors.has(node.id);
      const children = node.children ? build(node.children, insideMatch || isMatched) : [];
      if (keep) {
        result.push({ ...node, children: children.length > 0 ? children : undefined });
      }
    }
    return result;
  };
  return build(nodes, false);
}

function collectExpandableKeys(nodes: TreeNode[], maxLevel: number, level: number, keys: Set<string>) {
  for (const node of nodes) {
    if (node.children?.length) {
      if (level < maxLevel) keys.add(node.id);
      collectExpandableKeys(node.children, maxLevel, level + 1, keys);
    }
  }
}

/**
 * TreeSelect - A dropdown component with tree view selection, built on the
 * generic `Tree` primitive. Supports local filtering of nodes.
 */
export function TreeSelect({
  data,
  value,
  onValueChange,
  placeholder = "Select an item",
  disabled = false,
  selectable,
  defaultExpandLevel,
  searchable = true,
  searchPlaceholder = "搜索…",
  triggerClassName,
  nodeClassName,
  className,
  renderNode,
}: TreeSelectProps) {
  const [open, setOpen] = React.useState(false);
  const [searchQuery, setSearchQuery] = React.useState("");
  const [expandedKeys, setExpandedKeys] = React.useState<string[]>([]);

  const visibleData = React.useMemo(() => filterTreeNodes(data, searchQuery), [data, searchQuery]);

  React.useEffect(() => {
    const keys = new Set<string>();
    const searching = searchQuery.trim().length > 0;
    const maxLevel = searching ? Number.MAX_SAFE_INTEGER : defaultExpandLevel ?? Number.MAX_SAFE_INTEGER;
    collectExpandableKeys(visibleData, maxLevel, 0, keys);
    setExpandedKeys([...keys]);
  }, [visibleData, searchQuery, defaultExpandLevel]);

  React.useEffect(() => {
    if (!open) setSearchQuery("");
  }, [open]);

  const treeData = React.useMemo<TreeTreeNode<TreeNode>[]>(() => {
    const convert = (nodes: TreeNode[]): TreeTreeNode<TreeNode>[] =>
      nodes.map((node) => ({
        key: node.id,
        data: node,
        children: node.children?.length ? convert(node.children) : undefined,
      }));
    return convert(visibleData);
  }, [visibleData]);

  // Find selected node for display (from full data so label resolves while filtered)
  const selectedNode = React.useMemo(() => {
    const findNode = (nodes: TreeNode[], id: string): TreeNode | null => {
      for (const node of nodes) {
        if (node.id === id) return node;
        if (node.children) {
          const found = findNode(node.children, id);
          if (found) return found;
        }
      }
      return null;
    };
    return value ? findNode(data, value) : null;
  }, [data, value]);

  const handleSelect = React.useCallback(
    (node: TreeTreeNode<TreeNode>) => {
      if (selectable && !selectable(node.data!)) {
        return;
      }
      onValueChange?.(node.data!.id);
      setOpen(false);
    },
    [onValueChange, selectable],
  );

  const renderTreeNode = React.useCallback(
    (ctx: TreeRenderContext<TreeNode>) => {
      const node = ctx.node.data!;
      if (renderNode) {
        return renderNode(node, ctx.level, { collapsed: !ctx.isExpanded, selected: ctx.isSelected });
      }
      const hasChildren = !!node.children?.length;
      const nodeSelectable = !selectable || selectable(node);
      return (
        <div
          className={cn(
            "ui-tree-item flex items-center gap-1 cursor-pointer py-1 px-2 transition-colors",
            nodeSelectable
              ? "hover:bg-accent hover:text-accent-foreground"
              : "hover:bg-accent/50",
            ctx.isSelected && "bg-accent text-accent-foreground",
            nodeClassName,
          )}
        >
          {hasChildren ? (
            <button
              type="button"
              aria-label={ctx.isExpanded ? "收起" : "展开"}
              className="inline-flex size-4 shrink-0 items-center justify-center rounded-sm hover:bg-accent"
              onClick={(event) => {
                event.stopPropagation();
                ctx.toggleExpand();
              }}
            >
              <ChevronRight
                className={cn("size-4 shrink-0 text-muted-foreground transition-transform", ctx.isExpanded && "rotate-90")}
              />
            </button>
          ) : (
            <span className="inline-block w-4" />
          )}
          <span className="truncate">{node.label || node.id}</span>
        </div>
      );
    },
    [renderNode, nodeClassName, selectable],
  );

  const showEmpty = data.length === 0;
  const showNoMatch = !showEmpty && treeData.length === 0;

  return (
    <Popover open={open} onOpenChange={setOpen} modal>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          role="combobox"
          aria-expanded={open}
          disabled={disabled}
          data-testid="tree-select-trigger"
          className={cn("w-full justify-between font-normal", triggerClassName)}
        >
          <span className={cn("truncate", !selectedNode && "text-muted-foreground")}>
            {selectedNode?.label || placeholder}
          </span>
          <ChevronDown className="ml-2 h-4 w-4 shrink-0 opacity-50" />
        </Button>
      </PopoverTrigger>
      <PopoverContent
        align="start"
        className="w-(--radix-popover-trigger-width) p-0"
        sideOffset={4}
        data-testid="tree-select-popover"
      >
        {searchable && (
          <div className="border-b p-2">
            <div className="relative">
              <Search className="absolute left-2 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
              <Input
                placeholder={searchPlaceholder}
                value={searchQuery}
                onChange={(event) => setSearchQuery(event.target.value)}
                className="pl-8"
                data-testid="tree-select-search"
              />
            </div>
          </div>
        )}
        <div className="ui-tree-panel max-h-75 overflow-auto">
          {showEmpty ? (
            <div className="p-4 text-center text-sm text-muted-foreground">暂无数据</div>
          ) : showNoMatch ? (
            <div className="p-4 text-center text-sm text-muted-foreground">无匹配结果</div>
          ) : (
            <Tree
              data={treeData}
              selectedKey={value}
              expandedKeys={expandedKeys}
              onExpandedKeysChange={setExpandedKeys}
              onSelect={handleSelect}
              renderNode={renderTreeNode}
              className={className}
              indent={16}
            />
          )}
        </div>
      </PopoverContent>
    </Popover>
  );
}
