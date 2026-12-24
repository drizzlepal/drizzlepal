"use client";

import * as React from "react";
import { ChevronDown, ChevronRight, Search, Loader2 } from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@workspace/ui/components/popover";
import { Checkbox } from "@workspace/ui/components/checkbox";

export interface TreeNodeData {
  id: string;
  name: string;
  parentId?: string;
  color?: string;
  data?: Record<string, unknown>;
  hasChildren?: boolean;
}

export interface TreeSelectMultipleProps {
  data: TreeNodeData[];
  value: string[];
  onValueChange: (value: string[]) => void;
  placeholder?: string;
  disabled?: boolean;
  getLabel?: (node: TreeNodeData) => string;
  className?: string;
  loadChildren?: (nodeId: string) => Promise<TreeNodeData[]>;
  loadingIds?: Set<string>;
  onSearch?: (query: string) => Promise<TreeNodeData[]>;
  searching?: boolean;
  /** 首次渲染时展开所有节点（含子类别），默认仅展开根节点。 */
  defaultExpandAll?: boolean;
  /** 节点右侧自定义操作区（如新建子节点按钮），点击不会触发节点选中/展开。 */
  renderNodeActions?: (node: TreeNodeData) => React.ReactNode;
}

type TreeNodeWithChildren = TreeNodeData & { children: TreeNodeWithChildren[] };

function buildTreeNodes(flatNodes: TreeNodeData[]): TreeNodeWithChildren[] {
  const nodeMap = new Map<string, TreeNodeWithChildren>();
  const roots: TreeNodeWithChildren[] = [];

  for (const node of flatNodes) {
    nodeMap.set(node.id, { ...node, children: [] });
  }

  for (const node of flatNodes) {
    const treeNode = nodeMap.get(node.id)!;
    if (node.parentId && nodeMap.has(node.parentId)) {
      const parent = nodeMap.get(node.parentId)!;
      parent.children.push(treeNode);
    } else {
      roots.push(treeNode);
    }
  }

  return roots;
}

export function TreeSelectMultiple({
  data,
  value,
  onValueChange,
  placeholder = "Select items",
  disabled = false,
  getLabel = (node) => node.name,
  className,
  loadChildren,
  loadingIds: externalLoadingIds,
  onSearch,
  searching: externalSearching,
  defaultExpandAll = false,
  renderNodeActions,
}: TreeSelectMultipleProps) {
  const [open, setOpen] = React.useState(false);
  
  const [expandedIds, setExpandedIds] = React.useState<Set<string>>(() => {
    if (defaultExpandAll) {
      return new Set(data.map((node) => node.id));
    }
    const rootIds = new Set<string>();
    const allIds = new Set(data.map(n => n.id));
    for (const node of data) {
      if (!node.parentId || !allIds.has(node.parentId)) {
        rootIds.add(node.id);
      }
    }
    return rootIds;
  });

  // 当 data 变化时，仅在没有展开状态时初始化根节点，避免刷新数据后折叠用户已展开的分支
  React.useEffect(() => {
    if (data.length === 0) return;
    const rootIds = new Set<string>();
    const allIds = new Set(data.map(n => n.id));
    for (const node of data) {
      if (!node.parentId || !allIds.has(node.parentId)) {
        rootIds.add(node.id);
      }
    }
    setExpandedIds((prev) => {
      if (defaultExpandAll) {
        // 若 prev 已包含所有节点 ID，则保持不变，避免 data 引用变化
        //（但内容不变）时触发不必要的状态更新导致无限重新渲染
        if (
          prev.size === allIds.size &&
          [...allIds].every((id) => prev.has(id))
        ) {
          return prev;
        }
        return new Set([...prev, ...allIds]);
      }
      return prev.size > 0 ? prev : rootIds;
    });
  }, [data, defaultExpandAll]);
  const [searchQuery, setSearchQuery] = React.useState("");
  const [internalLoadingIds, setInternalLoadingIds] = React.useState<Set<string>>(new Set());
  const [internalSearching, setInternalSearching] = React.useState(false);
  const [loadedChildren, setLoadedChildren] = React.useState<Map<string, TreeNodeData[]>>(new Map());
  const [searchResults, setSearchResults] = React.useState<TreeNodeData[] | null>(null);

  const loadingIds = externalLoadingIds ?? internalLoadingIds;
  const isSearching = externalSearching ?? internalSearching;

  const combinedData = React.useMemo(() => {
    if (searchResults) return searchResults;
    const allData = [...data];
    loadedChildren.forEach((children) => {
      allData.push(...children);
    });
    return allData;
  }, [data, loadedChildren, searchResults]);

  const treeData = React.useMemo(() => buildTreeNodes(combinedData), [combinedData]);

  const findNodeById = React.useCallback(
    (
      nodes: TreeNodeWithChildren[],
      nodeId: string,
    ): TreeNodeWithChildren | undefined => {
      for (const node of nodes) {
        if (node.id === nodeId) return node;
        if (node.children.length > 0) {
          const found = findNodeById(node.children, nodeId);
          if (found) return found;
        }
      }
      return undefined;
    },
    [],
  );

  const filteredData = React.useMemo(() => {
    if (!searchQuery.trim() || !onSearch) {
      return treeData;
    }

    if (searchResults) {
      return buildTreeNodes(searchResults);
    }

    const query = searchQuery.toLowerCase();
    const matchedIds = new Set<string>();
    const parentIds = new Set<string>();

    const findMatches = (nodes: TreeNodeWithChildren[]) => {
      for (const node of nodes) {
        const label = getLabel(node).toLowerCase();
        if (label.includes(query)) {
          matchedIds.add(node.id);
          let current: TreeNodeWithChildren | undefined = node;
          while (current?.parentId) {
            parentIds.add(current.parentId);
            current = findNodeById(treeData, current.parentId);
          }
        }
        if (node.children.length > 0) {
          findMatches(node.children);
        }
      }
    };

    findMatches(treeData);

    const filterTree = (
      nodes: TreeNodeWithChildren[],
    ): TreeNodeWithChildren[] => {
      const result: TreeNodeWithChildren[] = [];
      for (const node of nodes) {
        if (matchedIds.has(node.id) || parentIds.has(node.id)) {
          result.push({
            ...node,
            children: node.children.length > 0 ? filterTree(node.children) : [],
          });
        }
      }
      return result;
    };

    return filterTree(treeData);
  }, [treeData, searchQuery, getLabel, findNodeById, onSearch, searchResults]);

  React.useEffect(() => {
    if (searchQuery.trim() && onSearch) {
      const timer = setTimeout(async () => {
        setInternalSearching(true);
        try {
          const results = await onSearch(searchQuery);
          setSearchResults(results);
        } catch (error) {
          console.error("Search failed:", error);
          setSearchResults([]);
        } finally {
          setInternalSearching(false);
        }
      }, 300);
      return () => clearTimeout(timer);
    } else {
      setSearchResults(null);
    }
  }, [searchQuery, onSearch]);

  React.useEffect(() => {
    if (searchQuery.trim() && filteredData.length > 0) {
      const allIds = new Set<string>();
      const collectIds = (nodes: TreeNodeWithChildren[]) => {
        for (const node of nodes) {
          allIds.add(node.id);
          if (node.children.length > 0) {
            collectIds(node.children);
          }
        }
      };
      collectIds(filteredData);
      setExpandedIds((prev) => {
        if (prev.size === allIds.size && [...allIds].every((id) => prev.has(id))) {
          return prev;
        }
        return allIds;
      });
    } else if (!searchQuery.trim()) {
      setExpandedIds((prev) => {
        if (prev.size > 0) return prev;
        const rootIds = new Set<string>();
        const allIds = new Set(combinedData.map(n => n.id));
        for (const node of combinedData) {
          if (!node.parentId || !allIds.has(node.parentId)) {
            rootIds.add(node.id);
          }
        }
        return rootIds;
      });
    }
  }, [searchQuery, filteredData, combinedData]);

  const [prevLoadedChildren, setPrevLoadedChildren] = React.useState<Map<string, TreeNodeData[]>>(new Map());

  React.useEffect(() => {
    if (!open) {
      setSearchQuery("");
      setSearchResults(null);
    }
  }, [open]);

  React.useEffect(() => {
    loadedChildren.forEach((children, parentId) => {
      const prevChildren = prevLoadedChildren.get(parentId);
      if (children.length > 0 && (!prevChildren || prevChildren.length === 0)) {
        setExpandedIds(prev => new Set(prev).add(parentId));
      }
    });
    setPrevLoadedChildren(loadedChildren);
  }, [loadedChildren, prevLoadedChildren, open]);

  const handleToggleExpand = async (id: string) => {
    if (loadingIds.has(id)) return;

    const isExpanding = !expandedIds.has(id);
    
    if (isExpanding && loadChildren && !loadedChildren.has(id)) {
      setInternalLoadingIds(prev => new Set(prev).add(id));
      try {
        const children = await loadChildren(id);
        setLoadedChildren(prev => new Map(prev).set(id, children));
        setExpandedIds(prev => new Set(prev).add(id));
      } catch (error) {
        console.error("Failed to load children:", error);
      } finally {
        setInternalLoadingIds(prev => {
          const next = new Set(prev);
          next.delete(id);
          return next;
        });
      }
    } else {
      setExpandedIds(prev => {
        const next = new Set(prev);
        if (next.has(id)) {
          next.delete(id);
        } else {
          next.add(id);
        }
        return next;
      });
    }
  };

  const getAllChildIds = (node: TreeNodeWithChildren): string[] => {
    const ids: string[] = [];
    for (const child of node.children) {
      ids.push(child.id);
      if (child.children.length > 0) {
        ids.push(...getAllChildIds(child));
      }
    }
    return ids;
  };

  const findNode = (
    nodes: TreeNodeWithChildren[],
    nodeId: string,
  ): TreeNodeWithChildren | null => {
    for (const node of nodes) {
      if (node.id === nodeId) return node;
      if (node.children.length > 0) {
        const found = findNode(node.children, nodeId);
        if (found) return found;
      }
    }
    return null;
  };

  const findNodeInFilteredData = (nodeId: string): TreeNodeWithChildren | null => {
    if (filteredData === treeData) {
      return null;
    }
    return findNode(filteredData, nodeId);
  };

  const toggleSelect = (id: string) => {
    let node = findNode(treeData, id);
    if (!node) {
      node = findNodeInFilteredData(id);
    }
    if (!node) return;

    const allSelected = checkAllSelected(node);
    const someSelected = checkSomeSelected(node);

    if (node.children.length > 0) {
      const childIds = getAllChildIds(node);

      if (allSelected) {
        onValueChange(value.filter((v) => v !== id && !childIds.includes(v)));
      } else if (someSelected) {
        const childrenToDeselect = childIds.filter((cid) =>
          value.includes(cid),
        );
        onValueChange(value.filter((v) => !childrenToDeselect.includes(v)));
      } else {
        onValueChange([...new Set([...value, id, ...childIds])]);
      }
    } else {
      if (value.includes(id)) {
        onValueChange(value.filter((v) => v !== id));
      } else {
        onValueChange([...value, id]);
      }
    }
  };

  const isSelected = (id: string) => value.includes(id);

  const checkAllSelected = (node: TreeNodeWithChildren): boolean => {
    if (node.children.length === 0) return isSelected(node.id);
    return node.children.every((child) => checkAllSelected(child));
  };

  const checkSomeSelected = (node: TreeNodeWithChildren): boolean => {
    if (node.children.length === 0) return isSelected(node.id);
    return node.children.some(
      (child) => checkAllSelected(child) || checkSomeSelected(child),
    );
  };

  const selectedLabels = React.useMemo(() => {
    if (value.length === 0) return "";
    if (value.length === 1) {
      const node = combinedData.find((n) => n.id === value[0]);
      if (node) return getLabel(node);
      return `已选择 ${value.length} 项`;
    }
    return `已选择 ${value.length} 项`;
  }, [value, combinedData, getLabel]);

  const renderNode = (node: TreeNodeWithChildren, level: number = 0) => {
    const isExpanded = expandedIds.has(node.id);
    const hasChildren = node.children.length > 0 || node.hasChildren;
    const isLoading = loadingIds.has(node.id);

    return (
      <div key={node.id}>
        <div
          className={cn(
            "ui-tree-item flex items-center gap-1 px-2 py-1.5 cursor-pointer hover:bg-accent hover:text-accent-foreground",
            isSelected(node.id) && "bg-accent",
          )}
          style={{ paddingLeft: `${level * 16 + 8}px` }}
          onClick={() => {
            if (hasChildren) {
              handleToggleExpand(node.id);
            } else {
              toggleSelect(node.id);
            }
          }}
        >
          {hasChildren ? (
            <button
              type="button"
              className="inline-flex size-4 shrink-0 items-center justify-center rounded hover:bg-accent disabled:cursor-not-allowed disabled:opacity-50"
              disabled={isLoading}
              onClick={(e) => {
                e.stopPropagation();
                handleToggleExpand(node.id);
              }}
            >
              {isLoading ? (
                <Loader2 className="h-3.5 w-3.5 shrink-0 animate-spin" />
              ) : isExpanded ? (
                <ChevronDown className="h-3.5 w-3.5 shrink-0" />
              ) : (
                <ChevronRight className="h-3.5 w-3.5 shrink-0" />
              )}
            </button>
          ) : (
            <span className="size-4 shrink-0" />
          )}

          <Checkbox
            checked={checkAllSelected(node)}
            indeterminate={
              !checkAllSelected(node) && checkSomeSelected(node)
                ? true
                : undefined
            }
            onCheckedChange={() => toggleSelect(node.id)}
            onClick={(e) => e.stopPropagation()}
          />

          {node.color && (
            <span
              className="size-3 shrink-0 rounded-dp-pill"
              style={{ backgroundColor: node.color }}
            />
          )}

          <span className="flex-1 truncate">{getLabel(node)}</span>

          {renderNodeActions ? (
            <span
              className="flex shrink-0 items-center gap-0.5"
              onClick={(event) => event.stopPropagation()}
            >
              {renderNodeActions(node)}
            </span>
          ) : null}
        </div>

        {hasChildren && isExpanded && (
          <div>
            {node.children.map((child) => renderNode(child, level + 1))}
          </div>
        )}
      </div>
    );
  };

  const hasSearchResults = searchQuery.trim() === "" || filteredData.length > 0;

  return (
    <Popover open={open} onOpenChange={setOpen} modal>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          role="combobox"
          aria-expanded={open}
          disabled={disabled}
          data-testid="tree-select-multiple-trigger"
          className={cn("w-full justify-between font-normal", className)}
        >
          <span
            className={cn("truncate", !value.length && "text-muted-foreground")}
          >
            {selectedLabels || placeholder}
          </span>
          <ChevronDown className="ml-2 h-4 w-4 shrink-0 opacity-50" />
        </Button>
      </PopoverTrigger>
      <PopoverContent
        align="start"
        className="w-(--radix-popover-trigger-width) p-0"
        sideOffset={4}
        data-testid="tree-select-multiple-popover"
      >
        <div className="p-2 border-b">
          <div className="relative">
            <Search className="absolute left-2 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              placeholder="搜索..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="pl-8"
            />
            {isSearching && (
              <Loader2 className="absolute right-2 top-1/2 -translate-y-1/2 h-4 w-4 animate-spin text-muted-foreground" />
            )}
          </div>
        </div>

        <div className="ui-tree-panel max-h-75 overflow-auto p-2">
          {combinedData.length === 0 ? (
            <div className="p-4 text-sm text-muted-foreground text-center">
              暂无数据
            </div>
          ) : !hasSearchResults ? (
            <div className="p-4 text-sm text-muted-foreground text-center">
              无匹配结果
            </div>
          ) : (
            filteredData.map((node) => renderNode(node))
          )}
        </div>
      </PopoverContent>
    </Popover>
  );
}
