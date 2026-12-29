"use client";

import * as React from "react";

import {
  TreeSelectMultiple,
  type TreeNodeData,
} from "@workspace/ui/components/tree-select-multiple";
import type { AdminRole } from "@workspace/domains-auth/domain";

const BUILTIN_GROUP_ID = "builtin";
const CUSTOM_GROUP_ID = "custom";

const GROUP_LABELS: Record<string, string> = {
  [BUILTIN_GROUP_ID]: "内置角色",
  [CUSTOM_GROUP_ID]: "自定义角色",
};

const GROUP_COLORS: Record<string, string> = {
  [BUILTIN_GROUP_ID]: "#64748b",
  [CUSTOM_GROUP_ID]: "#0ea5e9",
};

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

interface RolePickerProps {
  roles: AdminRole[];
  value: string[];
  onChange: (roleIds: string[]) => void;
  disabled?: boolean;
  placeholder?: string;
}

export function RolePicker({
  roles,
  value,
  onChange,
  disabled = false,
  placeholder = "选择角色…",
}: RolePickerProps) {
  const treeData = React.useMemo<TreeNodeData[]>(() => {
    const builtInList = roles.filter((r) => r.builtIn);
    const customList = roles.filter((r) => !r.builtIn);

    const nodes: TreeNodeData[] = [];

    // 内置角色分组
    if (builtInList.length > 0) {
      nodes.push({
        id: BUILTIN_GROUP_ID,
        name: GROUP_LABELS[BUILTIN_GROUP_ID]!,
        color: GROUP_COLORS[BUILTIN_GROUP_ID]!,
        hasChildren: true,
        data: { nodeType: "category" },
      });
      builtInList.forEach((r) => {
        nodes.push({
          id: r.id,
          name: r.name,
          parentId: BUILTIN_GROUP_ID,
          color: GROUP_COLORS[BUILTIN_GROUP_ID]!,
          data: { nodeType: "role", builtIn: true },
        });
      });
    }

    // 自定义角色分组
    if (customList.length > 0) {
      nodes.push({
        id: CUSTOM_GROUP_ID,
        name: GROUP_LABELS[CUSTOM_GROUP_ID]!,
        color: GROUP_COLORS[CUSTOM_GROUP_ID]!,
        hasChildren: true,
        data: { nodeType: "category" },
      });
      customList.forEach((r) => {
        nodes.push({
          id: r.id,
          name: r.name,
          parentId: CUSTOM_GROUP_ID,
          color: GROUP_COLORS[CUSTOM_GROUP_ID]!,
          data: { nodeType: "role", builtIn: false },
        });
      });
    }

    return nodes;
  }, [roles]);

  // 用 ref 存储最新的 treeData，让 onSearch 引用永远稳定
  const treeDataRef = React.useRef(treeData);
  treeDataRef.current = treeData;

  const onSearch = React.useCallback(
    (query: string): Promise<TreeNodeData[]> => {
      return Promise.resolve(filterTreeBySearch(treeDataRef.current, query));
    },
    [],
  );

  return (
    <TreeSelectMultiple
      data={treeData}
      value={value}
      onValueChange={onChange}
      onSearch={onSearch}
      placeholder={placeholder}
      disabled={disabled}
      defaultExpandAll
      getLabel={(node) => node.name}
    />
  );
}
