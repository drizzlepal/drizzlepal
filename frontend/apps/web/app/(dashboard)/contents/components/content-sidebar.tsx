"use client";

import { Check, ChevronRight, Folder, Tags } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Tree } from "@workspace/ui/components/Tree";
import type { TreeNode } from "@workspace/ui/components/Tree";
import { cn } from "@workspace/ui/lib/utils";
import type { ContentTagTreeNode } from "@workspace/domains-content/domain";

interface SidebarNodeData {
  kind: "category" | "tag";
  label: string;
  color?: string;
  count?: number;
}

interface ContentSidebarProps {
  tree: ContentTagTreeNode[];
  activeTagIds: string[];
  onTagToggle: (tagId: string) => void;
  onClear: () => void;
}

function buildTreeData(
  nodes: ContentTagTreeNode[],
): TreeNode<SidebarNodeData>[] {
  return nodes.map((category): TreeNode<SidebarNodeData> => ({
    key: `cat:${category.id}`,
    data: {
      kind: "category",
      label: category.name,
      count: category.children.length + category.tags.length,
    },
    children: [
      ...buildTreeData(category.children),
      ...category.tags.map(
        (tag): TreeNode<SidebarNodeData> => ({
          key: `tag:${tag.id}`,
          data: { kind: "tag", label: tag.name, color: tag.color },
        }),
      ),
    ],
  }));
}

export function ContentSidebar({
  tree,
  activeTagIds,
  onTagToggle,
  onClear,
}: ContentSidebarProps) {
  const activeSet = new Set(activeTagIds);

  return (
    <aside className="flex w-80 shrink-0 flex-col">
      <div className="flex min-h-0 flex-1 flex-col rounded-(--neu-radius-md) border border-border/70 bg-card/70 p-4 shadow-sm backdrop-blur">
        <div>
          <h2 className="flex items-center gap-2 text-base font-semibold tracking-[-0.02em]">
            <Tags className="size-4 text-primary" />
            内容标签
          </h2>
          <p className="mt-1 text-xs text-muted-foreground">
            按标签类别与标签筛选内容（多选为并集）
          </p>
        </div>

        <div className="mt-3 min-h-0 flex-1 overflow-hidden rounded-md">
          {tree.length > 0 ? (
            <Tree<SidebarNodeData>
              data={buildTreeData(tree)}
              defaultExpandLevel={3}
              onSelect={(node) => {
                if (node.data?.kind === "tag") {
                  onTagToggle(node.key.slice("tag:".length));
                }
              }}
              aria-label="内容标签树"
              renderNode={({ node, isExpanded, isLeaf, isSelected, toggleExpand }) => {
                const item = node.data;
                if (item?.kind === "tag") {
                  const isActive = activeSet.has(node.key.slice("tag:".length));
                  return (
                    <div
                      className={cn(
                        "flex min-h-(--control-h-md) items-center gap-2 rounded-lg px-2 py-1.5 text-sm transition-colors",
                        isActive
                          ? "bg-accent text-accent-foreground"
                          : "hover:bg-accent/50",
                      )}
                    >
                      {isActive ? (
                        <Check className="size-4 shrink-0 text-primary" />
                      ) : (
                        <span
                          className="size-4 shrink-0 rounded-full border border-border/50"
                          style={{ backgroundColor: item.color ?? "transparent" }}
                        />
                      )}
                      <span className="flex-1 truncate">{item.label}</span>
                    </div>
                  );
                }
                return (
                  <div
                    className={cn(
                      "flex min-h-(--control-h-md) items-center gap-2 rounded-lg px-2 py-1.5 text-sm transition-colors",
                      isSelected ? "bg-accent/50" : "hover:bg-accent/50",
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
                      {!isLeaf && (
                        <ChevronRight
                          className={cn(
                            "size-4 transition-transform",
                            isExpanded && "rotate-90",
                          )}
                        />
                      )}
                    </button>
                    <Folder className="size-4 shrink-0 text-primary" />
                    <span className="flex-1 truncate font-medium">{item?.label}</span>
                    {typeof item?.count === "number" ? (
                      <span className="rounded-full bg-muted px-2 py-0.5 text-xs text-muted-foreground">
                        {item.count}
                      </span>
                    ) : null}
                  </div>
                );
              }}
            />
          ) : (
            <p className="py-8 text-center text-sm text-muted-foreground">
              暂无标签
            </p>
          )}
        </div>

        <div className="mt-3 flex items-center justify-between gap-2 border-t border-border/60 pt-3">
          <div className="min-w-0">
            <div className="text-[0.6875rem] font-medium uppercase tracking-[0.08em] text-muted-foreground">
              已选标签
            </div>
            <div className="mt-0.5 truncate text-sm font-medium">
              {activeTagIds.length > 0 ? `${activeTagIds.length} 个` : "未筛选标签"}
            </div>
          </div>
          {activeTagIds.length > 0 ? (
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
      </div>
    </aside>
  );
}
