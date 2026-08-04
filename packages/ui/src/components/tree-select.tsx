import * as React from "react";
import { ChevronDown } from "lucide-react";

import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@workspace/ui/components/popover";
import { TreeView, type TreeNode, type TreeViewProps } from "@workspace/ui/components/tree-view";

/**
 * TreeSelect component props
 */
export interface TreeSelectProps extends Omit<
  TreeViewProps,
  "onSelectionChange" | "selectedIds"
> {
  /** Selected node ID (controlled) */
  value?: string;
  /** Callback when value changes */
  onValueChange?: (value: string | undefined) => void;
  /** Placeholder text when no value is selected */
  placeholder?: string;
  /** Whether the component is disabled */
  disabled?: boolean;
  /** Class name for the trigger button */
  triggerClassName?: string;
}

/**
 * TreeSelect - A dropdown component with tree view selection
 *
 * @example
 * ```tsx
 * const [value, setValue] = useState<string>()
 *
 * <TreeSelect
 *   data={treeData}
 *   value={value}
 *   onValueChange={setValue}
 *   placeholder="Select an item"
 * />
 * ```
 */
export function TreeSelect({
  data,
  value,
  onValueChange,
  placeholder = "Select an item",
  disabled = false,
  triggerClassName,
  nodeClassName,
  ...props
}: TreeSelectProps) {
  const [open, setOpen] = React.useState(false);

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

  const handleSelectionChange = (ids: string[]) => {
    const newValue = ids[0];
    onValueChange?.(newValue || undefined);
    setOpen(false);
  };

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
          <span
            className={cn("truncate", !selectedNode && "text-muted-foreground")}
          >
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
        <div className="max-h-75 overflow-auto rounded-md border">
          <TreeView
            data={data}
            selectedIds={value ? [value] : []}
            onSelectionChange={handleSelectionChange}
            nodeClassName={nodeClassName}
            {...props}
          />
        </div>
      </PopoverContent>
    </Popover>
  );
}

