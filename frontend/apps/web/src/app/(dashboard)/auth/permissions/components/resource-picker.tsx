"use client";

import * as React from "react";

import {
  TreeSelectMultiple,
  type TreeNodeData,
} from "@workspace/ui/components/tree-select-multiple";
import type { AdminResource } from "@workspace/domains-auth/domain";

const RESOURCE_TYPE_LABELS: Record<string, string> = {
  API: "API 接口",
  MENU: "菜单",
  PAGE: "页面",
  BUTTON: "按钮",
};

const RESOURCE_TYPE_COLORS: Record<string, string> = {
  API: "#0ea5e9",
  MENU: "#8b5cf6",
  PAGE: "#22c55e",
  BUTTON: "#f97316",
};

const TYPE_PREFIX = "TYPE:";

interface ResourcePickerProps {
  resources: AdminResource[];
  value: string[];
  onChange: (resourceIds: string[]) => void;
  disabled?: boolean;
  placeholder?: string;
}

/** 按名称模糊过滤树节点，保留匹配节点及其所有祖先。 */
function filterTreeBySearch(nodes: TreeNodeData[], query: string): TreeNodeData[] {
  const q = query.trim().toLowerCase();
  if (!q) return nodes;

  const matchedIds = new Set<string>();
  const idToNode = new Map(nodes.map((n) => [n.id, n]));
  const allIds = new Set(idToNode.keys());

  // 第一步：找出名称匹配的节点
  for (const node of nodes) {
    if (node.name.toLowerCase().includes(q)) {
      matchedIds.add(node.id);
    }
  }

  // 第二步：收集所有匹配节点的祖先，以维持树结构
  const collectAncestors = (id: string) => {
    const node = idToNode.get(id);
    if (node?.parentId && allIds.has(node.parentId) && !matchedIds.has(node.parentId)) {
      matchedIds.add(node.parentId);
      collectAncestors(node.parentId);
    }
  };

  matchedIds.forEach((id) => collectAncestors(id));

  return nodes.filter((n) => matchedIds.has(n.id));
}

export function ResourcePicker({
  resources,
  value,
  onChange,
  disabled = false,
  placeholder = "选择资源…",
}: ResourcePickerProps) {
  const treeData = React.useMemo<TreeNodeData[]>(() => {
    const byType = new Map<string, AdminResource[]>();
    resources.forEach((r) => {
      const list = byType.get(r.type) ?? [];
      list.push(r);
      byType.set(r.type, list);
    });

    const nodes: TreeNodeData[] = [];
    // 按 type 字母顺序排列，保证展示顺序稳定
    const sortedTypes = Array.from(byType.keys()).sort();
    sortedTypes.forEach((type) => {
      const resList = byType.get(type)!;
      nodes.push({
        id: `${TYPE_PREFIX}${type}`,
        name: RESOURCE_TYPE_LABELS[type] ?? type,
        color: RESOURCE_TYPE_COLORS[type],
        hasChildren: true,
        data: { nodeType: "category", resourceType: type },
      });
      resList.forEach((r) => {
        nodes.push({
          id: r.id,
          name: r.name,
          parentId: `${TYPE_PREFIX}${type}`,
          color: RESOURCE_TYPE_COLORS[type],
          data: {
            nodeType: "resource",
            resourceType: r.type,
            builtIn: r.builtIn,
          },
        });
      });
    });
    return nodes;
  }, [resources]);

  // 用 ref 存储最新的 treeData，让 onSearch 引用永远稳定
  const treeDataRef = React.useRef(treeData);
  treeDataRef.current = treeData;

  const onSearch = React.useCallback(
    (query: string): Promise<TreeNodeData[]> => {
      return Promise.resolve(filterTreeBySearch(treeDataRef.current, query));
    },
    [],
  );

  const onValueChange = React.useCallback(
    (next: string[]) => {
      // 过滤掉虚拟的类型节点，只保留真实的资源 ID
      const realResourceIds = next.filter((id) => !id.startsWith(TYPE_PREFIX));
      onChange(realResourceIds);
    },
    [onChange],
  );

  return (
    <TreeSelectMultiple
      data={treeData}
      value={value}
      onValueChange={onValueChange}
      onSearch={onSearch}
      placeholder={placeholder}
      disabled={disabled}
      defaultExpandAll
      getLabel={(node) => node.name}
    />
  );
}
