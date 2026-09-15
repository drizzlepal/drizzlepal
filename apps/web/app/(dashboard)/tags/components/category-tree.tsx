"use client";

import { useMemo } from "react";
import {
  ChevronRight,
  FolderTree,
  Pencil,
  Plus,
  Tag as TagIcon,
  Trash2,
} from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { ResizableContainer } from "@workspace/ui/components/resizable-container";
import { Tree } from "@workspace/ui/components/Tree";
import { cn } from "@workspace/ui/lib/utils";
import type { TagCategory, TagCategoryTreeNode } from "@workspace/domains-tag/domain";
import { Permission, useHasResource } from "@/components/permission";
import {
  buildCategoryTreeData,
  type CategoryTreeData,
} from "./tree-utils";

interface CategoryTreeProps {
  tree: TagCategoryTreeNode[];
  selectedKey: string;
  onSelect: (key: string) => void;
  onCreate: (parentId?: string) => void;
  onEdit: (category: TagCategory) => void;
  onDelete: (category: TagCategory) => void;
}

export function CategoryTree({
  tree,
  selectedKey,
  onSelect,
  onCreate,
  onEdit,
  onDelete,
}: CategoryTreeProps) {
  const categoryTreeData = useMemo(() => buildCategoryTreeData(tree), [tree]);
  const rootNode = categoryTreeData[0];
  const canDeleteBuiltIn = useHasResource("button.admin.builtin.delete");

  return (
    <ResizableContainer
      direction="horizontal"
      defaultSize={25}
      minSize={25}
      className="shrink-0 overflow-hidden rounded-[1.25rem] border border-border/70 bg-card/70 shadow-sm backdrop-blur"
    >
      <div className="flex h-full flex-col p-4">
        <div className="flex shrink-0 items-center justify-between gap-3">
          <div>
            <h1 className="text-base font-semibold tracking-[-0.02em]">标签分类</h1>
            <p className="mt-1 text-sm text-muted-foreground">侧边树维护分类层级</p>
          </div>
          <Permission resource="button.admin.tag-categories.create">
            <Button size="sm" onClick={() => onCreate(selectedKey)}>
              <Plus />
              新建
            </Button>
          </Permission>
        </div>
        <div className="mt-4 flex min-h-0 flex-1 flex-col rounded-2xl border border-border/60 bg-background/70 p-2">
          {rootNode?.children?.length ? (
            <Tree
              data={categoryTreeData}
              selectedKey={selectedKey}
              defaultExpandLevel={2}
              onSelect={(node) => onSelect(node.key)}
              aria-label="标签分类树"
              renderNode={({ node, isExpanded, isLeaf, isSelected, toggleExpand }) => {
                const item = node.data as CategoryTreeData;
                const isRoot = item?.isRoot;
                return (
                  <div
                    className={cn(
                      "group flex min-h-(--control-h-md) items-center gap-2 rounded-lg px-2 py-1.5 text-sm transition-colors",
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
                      <TagIcon className="size-4 shrink-0 text-primary" />
                    ) : (
                      <FolderTree className="size-4 shrink-0 text-primary" />
                    )}
                    <span className="flex-1 truncate">{item?.name ?? node.key}</span>
                    {item?.builtIn ? (
                      <span className="shrink-0 rounded-full border border-border bg-muted/50 px-2 py-0.5 text-xs text-muted-foreground">
                        内置
                      </span>
                    ) : null}
                    {!isRoot ? (
                      <div className="flex items-center gap-0.5 opacity-0 transition-opacity group-hover:opacity-100">
                        <Permission resource="button.admin.tag-categories.update">
                          <button
                            type="button"
                            className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-foreground"
                            onClick={(event) => {
                              event.stopPropagation();
                              onEdit(item as TagCategory);
                            }}
                          >
                            <Pencil className="size-3.5" />
                          </button>
                        </Permission>
                        {(!item?.builtIn || canDeleteBuiltIn) ? (
                          <Permission resource="button.admin.tag-categories.delete">
                            <button
                              type="button"
                              className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-destructive"
                              onClick={(event) => {
                                event.stopPropagation();
                                onDelete(item as TagCategory);
                              }}
                            >
                              <Trash2 className="size-3.5" />
                            </button>
                          </Permission>
                        ) : null}
                      </div>
                    ) : null}
                  </div>
                );
              }}
            />
          ) : (
            <EmptyState
              icon={<FolderTree className="text-muted-foreground" />}
              title="暂无标签分类"
              description="先创建分类，再在右侧录入具体标签。"
            />
          )}
        </div>
      </div>
    </ResizableContainer>
  );
}
