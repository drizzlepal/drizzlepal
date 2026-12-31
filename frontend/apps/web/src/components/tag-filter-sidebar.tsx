"use client";

import { useMemo } from "react";
import { Check, ChevronRight, Folder, Minus, Tags } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { ResizableContainer } from "@workspace/ui/components/resizable-container";
import { Tree } from "@workspace/ui/components/Tree";
import type { TreeNode } from "@workspace/ui/components/Tree";
import { cn } from "@workspace/ui/lib/utils";
import {
  categoryFilterKey,
  computeCategoryState,
  parseFilterKey,
  tagFilterKey,
  type CategoryCheckState,
  type TagFilterTreeNode,
} from "@/lib/models/tag-filter";

export {
  categoryFilterKey,
  collectDescendantTagKeys,
  computeCategoryState,
  parseFilterKey,
  tagFilterKey,
  toggleFilterKeys,
  type CategoryCheckState,
  type TagFilterTreeNode,
} from "@/lib/models/tag-filter";

interface SidebarData {
  kind: "category" | "tag";
  label: string;
  count?: number;
  color?: string | null;
}

function toTreeData(
  nodes: TagFilterTreeNode[],
  counts?: Record<string, number>,
): TreeNode<SidebarData>[] {
  return nodes.flatMap((node): TreeNode<SidebarData>[] => {
    const children: TreeNode<SidebarData>[] = [
      ...toTreeData(node.children, counts),
      ...node.tags.map(
        (tag): TreeNode<SidebarData> => ({
          key: tagFilterKey(tag.id),
          data: {
            kind: "tag",
            label: tag.name,
            color: tag.color,
            count: counts?.[tagFilterKey(tag.id)],
          },
        }),
      ),
    ];
    return [
      {
        key: categoryFilterKey(node.id),
        data: {
          kind: "category",
          label: node.name,
          count: counts?.[categoryFilterKey(node.id)],
        },
        children: children.length > 0 ? children : undefined,
      },
    ];
  });
}

interface TagFilterSidebarProps {
  /** 类别+标签树（内容/资源等标签子树）。 */
  tree: TagFilterTreeNode[];
  /** 已选标签 key 列表（仅 `tag:*`；类别由子孙标签推导勾选态）。 */
  activeKeys: string[];
  /** 点击类别或标签后的回调（级联已算好，只需写入状态/URL）。 */
  onToggle: (key: string) => void;
  /** 清除全部筛选。 */
  onClear: () => void;
  /** 各节点计数，key 为 `cat:*` / `tag:*`；不传则不展示计数。 */
  counts?: Record<string, number>;
  title: string;
  description: string;
  ariaLabel?: string;
  /** 类别节点是否可点击（默认 true）。 */
  categorySelectable?: boolean;
  /** 用可拖拽容器包裹（默认 false，固定 w-80）。 */
  resizable?: boolean;
  /** 树默认展开层级（默认 2）。 */
  defaultExpandLevel?: number;
  emptyDescription?: string;
}

/**
 * 标签筛选侧边栏：类别+标签树，多选为并集。
 * 点类别级联全选/取消其子孙标签；类别勾选态由子孙标签推导（全选/半选）。
 * 内容管理/资源管理等「按标签筛选列表」页面共用。
 */
export function TagFilterSidebar({
  tree,
  activeKeys,
  onToggle,
  onClear,
  counts,
  title,
  description,
  ariaLabel = "标签树",
  categorySelectable = true,
  resizable = false,
  defaultExpandLevel = 2,
  emptyDescription = "先到标签管理创建标签类别与标签。",
}: TagFilterSidebarProps) {
  const activeSet = useMemo(() => new Set(activeKeys), [activeKeys]);
  const treeData = useMemo(() => toTreeData(tree, counts), [tree, counts]);

  const body = (
    <>
      <div>
        <h1 className="flex items-center gap-2 text-base font-semibold tracking-[-0.02em]">
          <Tags className="size-4 text-primary" />
          {title}
        </h1>
        <p className="mt-1 text-sm text-muted-foreground">{description}</p>
      </div>
      <div className="mt-4 flex min-h-0 flex-1 flex-col rounded-2xl border border-border/60 bg-background/70 p-2">
        {treeData.length > 0 ? (
          <Tree<SidebarData>
            data={treeData}
            defaultExpandLevel={defaultExpandLevel}
            indent={0}
            indentGuides
            onSelect={(node) => {
              if (node.data?.kind === "category" && !categorySelectable) return;
              onToggle(node.key);
            }}
            aria-label={ariaLabel}
            renderNode={({ node, isExpanded, isLeaf, toggleExpand }) => {
              const item = node.data;
              if (item?.kind === "tag") {
                const isActive = activeSet.has(node.key);
                return (
                  <div className="flex min-h-(--control-h-md) items-center gap-2 rounded-lg px-2 py-1.5 text-sm transition-colors hover:bg-accent/50">
                    <span
                      aria-hidden
                      className="inline-flex size-5 shrink-0 items-center justify-center"
                    >
                      <span className="size-4" />
                    </span>
                    <span
                      aria-hidden
                      className={cn(
                        "inline-flex size-4 shrink-0 items-center justify-center rounded-sm border transition-colors",
                        isActive
                          ? "border-primary bg-primary text-primary-foreground"
                          : "border-muted-foreground/40 bg-background",
                      )}
                    >
                      {isActive ? (
                        <Check className="size-3" strokeWidth={3} />
                      ) : null}
                    </span>
                    <span
                      className="size-4 shrink-0 rounded-full border border-border/50"
                      style={{ backgroundColor: item.color ?? "transparent" }}
                    />
                    <span className="flex-1 truncate">{item.label}</span>
                    {typeof item.count === "number" ? (
                      <span className="shrink-0 rounded-full bg-muted px-2 py-0.5 text-xs text-muted-foreground">
                        {item.count}
                      </span>
                    ) : null}
                  </div>
                );
              }
              const categoryId = parseFilterKey(node.key, "cat");
              const checkState: CategoryCheckState = categoryId
                ? computeCategoryState(tree, activeSet, categoryId)
                : "unchecked";
              return (
                <div className="flex min-h-(--control-h-md) items-center gap-2 rounded-lg px-2 py-1.5 text-sm transition-colors hover:bg-accent/50">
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
                        className={cn(
                          "size-4 transition-transform",
                          isExpanded && "rotate-90",
                        )}
                      />
                    ) : (
                      <span className="size-4" />
                    )}
                  </button>
                  <span
                    aria-hidden
                    className={cn(
                      "inline-flex size-4 shrink-0 items-center justify-center rounded-sm border transition-colors",
                      checkState === "unchecked"
                        ? "border-muted-foreground/40 bg-background"
                        : "border-primary bg-primary text-primary-foreground",
                    )}
                  >
                    {checkState === "checked" ? (
                      <Check className="size-3" strokeWidth={3} />
                    ) : checkState === "indeterminate" ? (
                      <Minus className="size-3" strokeWidth={3} />
                    ) : null}
                  </span>
                  <Folder className="size-4 shrink-0 text-primary" />
                  <span className="flex-1 truncate font-medium">
                    {item?.label ?? node.key}
                  </span>
                  {typeof item?.count === "number" ? (
                    <span className="shrink-0 rounded-full bg-muted px-2 py-0.5 text-xs text-muted-foreground">
                      {item.count}
                    </span>
                  ) : null}
                </div>
              );
            }}
          />
        ) : (
          <EmptyState
            icon={<Tags className="text-muted-foreground" />}
            title="暂无标签"
            description={emptyDescription}
          />
        )}
      </div>
      <div className="mt-3 flex items-center justify-between gap-2 border-t border-border/60 pt-3">
        <div className="min-w-0">
          <div className="text-[0.6875rem] font-medium uppercase tracking-[0.08em] text-muted-foreground">
            已选筛选
          </div>
          <div className="mt-0.5 truncate text-sm font-medium">
            {activeKeys.length > 0 ? `${activeKeys.length} 项` : "未筛选"}
          </div>
        </div>
        {activeKeys.length > 0 ? (
          <Button
            variant="ghost"
            size="sm"
            className="shrink-0 text-muted-foreground"
            onClick={onClear}
          >
            清除
          </Button>
        ) : null}
      </div>
    </>
  );

  if (resizable) {
    return (
      <ResizableContainer
        direction="horizontal"
        defaultSize={25}
        minSize={25}
        className="h-full min-h-0 shrink-0 overflow-hidden rounded-[1.25rem] border border-border/70 bg-card/70 shadow-sm backdrop-blur"
      >
        <div className="flex h-full min-h-0 flex-col overflow-hidden p-4">{body}</div>
      </ResizableContainer>
    );
  }

  return (
    <aside className="flex h-full min-h-0 w-80 shrink-0 flex-col">
      <div className="flex min-h-0 flex-1 flex-col overflow-hidden rounded-(--neu-radius-md) border border-border/70 bg-card/70 p-4 shadow-sm backdrop-blur">
        {body}
      </div>
    </aside>
  );
}
