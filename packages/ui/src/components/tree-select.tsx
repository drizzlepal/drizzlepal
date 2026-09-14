import * as React from "react";
import { ChevronDown, ChevronRight } from "lucide-react";

import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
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
 * TreeSelect - A dropdown component with tree view selection, built on the
 * generic `Tree` primitive.
 */
export function TreeSelect({
  data,
  value,
  onValueChange,
  placeholder = "Select an item",
  disabled = false,
  selectable,
  defaultExpandLevel,
  triggerClassName,
  nodeClassName,
  className,
  renderNode,
}: TreeSelectProps) {
  const [open, setOpen] = React.useState(false);

  const treeData = React.useMemo<TreeTreeNode<TreeNode>[]>(() => {
    const convert = (nodes: TreeNode[]): TreeTreeNode<TreeNode>[] =>
      nodes.map((node) => ({
        key: node.id,
        data: node,
        children: node.children?.length ? convert(node.children) : undefined,
      }));
    return convert(data);
  }, [data]);

  // Find selected node for display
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
      return (
        <div
          className={cn(
            "ui-tree-item flex items-center gap-1 cursor-pointer py-1 px-2 transition-colors",
            ctx.isSelected && "bg-accent text-accent-foreground",
            nodeClassName,
          )}
        >
          {hasChildren && (
            <ChevronRight
              className={cn(
                "size-4 shrink-0 text-muted-foreground transition-transform",
                ctx.isExpanded && "rotate-90",
              )}
            />
          )}
          {!hasChildren && <span className="inline-block w-4" />}
          <span className="truncate">{node.label || node.id}</span>
        </div>
      );
    },
    [renderNode, nodeClassName],
  );

  return (
    <Popover open={open} onOpenChange={setOpen}>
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
        <div className="ui-tree-panel max-h-75 overflow-auto">
          <Tree
            data={treeData}
            selectedKey={value}
            defaultExpandLevel={defaultExpandLevel}
            onSelect={handleSelect}
            renderNode={renderTreeNode}
            className={className}
            indent={16}
          />
        </div>
      </PopoverContent>
    </Popover>
  );
}
