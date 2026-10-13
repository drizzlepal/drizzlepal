import * as React from "react"

export interface TreeNode<T = unknown> {
  key: string
  children?: TreeNode<T>[]
  data?: T
}

export interface TreeRenderContext<T = unknown> {
  node: TreeNode<T>
  level: number
  isExpanded: boolean
  isLeaf: boolean
  isSelected: boolean
  toggleExpand: () => void
}

export interface TreeProps<T = unknown> {
  data: TreeNode<T>[]
  expandedKeys?: string[]
  defaultExpandedKeys?: string[]
  defaultExpandLevel?: number
  onExpandedKeysChange?: (keys: string[]) => void
  selectedKey?: string
  onSelect?: (node: TreeNode<T>) => void
  renderNode: (ctx: TreeRenderContext<T>) => React.ReactNode
  className?: string
  indent?: number
  indentGuides?: boolean
  "aria-label"?: string
}

export interface VisibleTreeNode<T = unknown> {
  node: TreeNode<T>
  level: number
  isLeaf: boolean
  isExpanded: boolean
}

export interface TreeRowProps<T = unknown> {
  node: TreeNode<T>
  level: number
  indent: number
  isExpanded: boolean
  isSelected: boolean
  isFocused: boolean
  renderNode: TreeProps<T>["renderNode"]
  onToggleExpand: (nodeKey: string) => void
  onSelect?: (node: TreeNode<T>) => void
  onKeyDown: (event: React.KeyboardEvent<HTMLDivElement>, node: TreeNode<T>) => void
  registerRow: (nodeKey: string, element: HTMLDivElement | null) => void
  children?: React.ReactNode
}
