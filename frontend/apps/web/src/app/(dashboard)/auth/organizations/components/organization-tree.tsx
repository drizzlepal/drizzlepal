"use client";

import { useMemo } from "react";
import { ChevronRight, FolderTree, Plus, Building2, Pencil, Trash2 } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { ResizableContainer } from "@workspace/ui/components/resizable-container";
import { Tree } from "@workspace/ui/components/Tree";
import type { TreeNode } from "@workspace/ui/components/Tree";
import { cn } from "@workspace/ui/lib/utils";
import type { Organization, OrganizationTreeNode } from "@workspace/domains-auth/domain";

interface OrganizationTreeProps {
  tree: OrganizationTreeNode[];
  selectedKey: string;
  onSelect: (key: string) => void;
  onCreate: (parentId?: string) => void;
  onEdit: (organization: Organization) => void;
  onDelete: (organization: Organization) => void;
}

interface OrganizationTreeData {
  id: string;
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
  isRoot?: boolean;
}

function toTreeData(nodes: OrganizationTreeNode[]): TreeNode<OrganizationTreeData>[] {
  return nodes.map((node) => ({
    key: node.id,
    data: {
      id: node.id,
      name: node.name,
      parentId: node.parentId,
      sort: node.sort,
      description: node.description,
    },
    children: toTreeData(node.children),
  }));
}

function buildTreeData(tree: OrganizationTreeNode[]) {
  return [
    {
      key: "__all__",
      data: { id: "__all__", name: "全部组织", isRoot: true },
      children: toTreeData(tree),
    },
  ];
}

export function OrganizationTree({
  tree,
  selectedKey,
  onSelect,
  onCreate,
  onEdit,
  onDelete,
}: OrganizationTreeProps) {
  const treeData = useMemo(() => buildTreeData(tree), [tree]);
  const rootNode = treeData[0];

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
            <h1 className="text-base font-semibold tracking-[-0.02em]">组织结构</h1>
            <p className="mt-1 text-sm text-muted-foreground">维护组织树与层级关系</p>
          </div>
          <Button size="sm" onClick={() => onCreate(selectedKey)}>
            <Plus />
            新建
          </Button>
        </div>
        <div className="mt-4 flex min-h-0 flex-1 flex-col rounded-2xl border border-border/60 bg-background/70 p-2">
          {rootNode?.children?.length ? (
            <Tree
              data={treeData}
              selectedKey={selectedKey}
              defaultExpandLevel={2}
              onSelect={(node) => onSelect(node.key)}
              aria-label="组织树"
              renderNode={({ node, isExpanded, isLeaf, isSelected, toggleExpand }) => {
                const item = node.data as OrganizationTreeData;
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
                        <ChevronRight className={cn("size-4 transition-transform", isExpanded && "rotate-90")} />
                      ) : (
                        <span className="size-4" />
                      )}
                    </button>
                    {isRoot ? (
                      <Building2 className="size-4 shrink-0 text-primary" />
                    ) : (
                      <FolderTree className="size-4 shrink-0 text-primary" />
                    )}
                    <span className="flex-1 truncate">{item?.name ?? node.key}</span>
                    {!isRoot ? (
                      <div className="flex items-center gap-0.5 opacity-0 transition-opacity group-hover:opacity-100">
                        <button
                          type="button"
                          className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-foreground"
                          onClick={(event) => {
                            event.stopPropagation();
                            onEdit(item as Organization);
                          }}
                        >
                          <Pencil className="size-3.5" />
                        </button>
                        <button
                          type="button"
                          className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-destructive"
                          onClick={(event) => {
                            event.stopPropagation();
                            onDelete(item as Organization);
                          }}
                        >
                          <Trash2 className="size-3.5" />
                        </button>
                      </div>
                    ) : null}
                  </div>
                );
              }}
            />
          ) : (
            <EmptyState
              icon={<FolderTree className="text-muted-foreground" />}
              title="暂无组织"
              description="先创建根组织或在上级组织下添加子节点。"
            />
          )}
        </div>
      </div>
    </ResizableContainer>
  );
}
