"use client";

import { useMemo } from "react";
import { ChevronRight, FolderTree, Tags } from "lucide-react";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { ResizableContainer } from "@workspace/ui/components/resizable-container";
import { Tree } from "@workspace/ui/components/Tree";
import type { TreeNode } from "@workspace/ui/components/Tree";
import { cn } from "@workspace/ui/lib/utils";

export interface CategoryTreeNode {
  id: string;
  name: string;
  children: CategoryTreeNode[];
}

interface SidebarData {
  id: string;
  name: string;
  count?: number;
  isRoot?: boolean;
}

interface ResourcesSidebarProps {
  categories: CategoryTreeNode[];
  counts: Record<string, number>;
  selectedKey: string;
  onSelect: (key: string) => void;
}

function toTreeData(
  categories: CategoryTreeNode[],
  counts: Record<string, number>,
): TreeNode<SidebarData>[] {
  return categories.map((node) => ({
    key: node.id,
    data: {
      id: node.id,
      name: node.name,
      count: counts[node.id] ?? 0,
    },
    children: toTreeData(node.children, counts),
  }));
}

export function ResourcesSidebar({
  categories,
  counts,
  selectedKey,
  onSelect,
}: ResourcesSidebarProps) {
  const treeData = useMemo(
    () => [
      {
        key: "__all__",
        data: {
          id: "__all__",
          name: "全部资源",
          count: counts.__all ?? 0,
          isRoot: true,
        },
        children: toTreeData(categories, counts),
      },
    ],
    [categories, counts],
  );
  const rootNode = treeData[0];

  return (
    <ResizableContainer
      direction="horizontal"
      defaultSize={25}
      minSize={25}
      className="shrink-0 overflow-hidden rounded-[1.25rem] border border-border/70 bg-card/70 shadow-sm backdrop-blur"
    >
      <div className="flex h-full flex-col p-4">
        <div>
          <h1 className="text-base font-semibold tracking-[-0.02em]">标签类别筛选</h1>
          <p className="mt-1 text-sm text-muted-foreground">按资源标签的类别筛选</p>
        </div>
        <div className="mt-4 flex min-h-0 flex-1 flex-col rounded-2xl border border-border/60 bg-background/70 p-2">
          {rootNode?.children?.length ? (
            <Tree
              data={treeData}
              selectedKey={selectedKey}
              defaultExpandLevel={2}
              onSelect={(node) => onSelect(node.key)}
              aria-label="标签类别树"
              renderNode={({ node, isExpanded, isLeaf, isSelected, toggleExpand }) => {
                const item = node.data as SidebarData;
                const isRoot = item?.isRoot;
                return (
                  <div
                    className={cn(
                      "flex min-h-(--control-h-md) items-center gap-2 rounded-lg px-2 py-1.5 text-sm transition-colors",
                      isSelected ? "bg-accent text-accent-foreground" : "hover:bg-accent/50",
                    )}
                  >
                    <button
                      type="button"
                      className="inline-flex size-5 items-center justify-center rounded-sm hover:bg-accent"
                      onClick={(event) => {
                        event.stopPropagation();
                        if (!isLeaf) toggleExpand();
                      }}
                    >
                      {!isLeaf ? (
                        <ChevronRight
                          className={cn("size-4 transition-transform", isExpanded && "rotate-90")}
                        />
                      ) : (
                        <span className="size-4" />
                      )}
                    </button>
                    {isRoot ? (
                      <Tags className="size-4 shrink-0 text-primary" />
                    ) : (
                      <FolderTree className="size-4 shrink-0 text-primary" />
                    )}
                    <span className="flex-1 truncate">{item?.name ?? node.key}</span>
                    {typeof item?.count === "number" && (
                      <span className="shrink-0 rounded-full bg-muted px-2 py-0.5 text-xs text-muted-foreground">
                        {item.count}
                      </span>
                    )}
                  </div>
                );
              }}
            />
          ) : (
            <EmptyState
              icon={<Tags className="text-muted-foreground" />}
              title="暂无标签类别"
              description="先到标签管理创建标签类别与标签。"
            />
          )}
        </div>
      </div>
    </ResizableContainer>
  );
}