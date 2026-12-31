"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";

interface TagCategoryNode {
  id: string;
  name: string;
  children?: TagCategoryNode[];
  settingCount?: number;
}

interface SettingsTreeProps {
  categories: TagCategoryNode[];
  selectedCategoryId: string | null;
  onSelectCategory: (categoryId: string | null) => void;
  className?: string;
}

function TreeItem({
  node,
  level,
  selected,
  onSelect,
}: {
  node: TagCategoryNode;
  level: number;
  selected: string | null;
  onSelect: (id: string) => void;
}) {
  const [expanded, setExpanded] = React.useState(true);
  const hasChildren = node.children && node.children.length > 0;
  const isSelected = selected === node.id;

  return (
    <div>
      <button
        type="button"
        onClick={() => {
          if (hasChildren) setExpanded(!expanded);
          onSelect(node.id);
        }}
        className={cn(
          "flex w-full items-center gap-1.5 rounded-[0.5rem] px-2 py-1.5 text-left text-[0.8125rem] transition-colors hover:bg-accent",
          isSelected && "bg-accent font-medium text-accent-foreground",
        )}
        style={{ paddingLeft: `${(level * 0.75 + 0.5) }rem` }}
      >
        {hasChildren && (
          <span className="text-muted-foreground text-[0.625rem]">
            {expanded ? "▼" : "▶"}
          </span>
        )}
        <span className="flex-1 truncate">{node.name}</span>
        {node.settingCount != null && node.settingCount > 0 && (
          <span className="text-muted-foreground text-[0.75rem]">{node.settingCount}</span>
        )}
      </button>
      {expanded && hasChildren && (
        <div>
          {node.children!.map((child) => (
            <TreeItem
              key={child.id}
              node={child}
              level={level + 1}
              selected={selected}
              onSelect={onSelect}
            />
          ))}
        </div>
      )}
    </div>
  );
}

export function SettingsTree({
  categories,
  selectedCategoryId,
  onSelectCategory,
  className,
}: SettingsTreeProps) {
  const totalCount = React.useMemo(() => {
    function count(nodes: TagCategoryNode[]): number {
      return nodes.reduce((sum, n) => sum + (n.settingCount || 0) + count(n.children || []), 0);
    }
    return count(categories);
  }, [categories]);

  return (
    <div className={cn("flex flex-col gap-1 overflow-y-auto", className)}>
      <button
        type="button"
        onClick={() => onSelectCategory(null)}
        className={cn(
          "flex w-full items-center gap-1.5 rounded-[0.5rem] px-2 py-1.5 text-left text-[0.8125rem] transition-colors hover:bg-accent",
          selectedCategoryId === null && "bg-accent font-medium text-accent-foreground",
        )}
      >
        <span className="flex-1">全部设置</span>
        <span className="text-muted-foreground text-[0.75rem]">{totalCount}</span>
      </button>
      {categories.map((cat) => (
        <TreeItem
          key={cat.id}
          node={cat}
          level={0}
          selected={selectedCategoryId}
          onSelect={onSelectCategory}
        />
      ))}
    </div>
  );
}
