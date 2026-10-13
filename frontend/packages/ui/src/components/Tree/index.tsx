"use client"

import * as React from "react"
import { cn } from "@workspace/ui/lib/utils"
import styles from "./styles.module.css"
import type { TreeNode, TreeProps, TreeRowProps, VisibleTreeNode } from "./types"

function collectExpandedKeysByLevel<T>(
  nodes: TreeNode<T>[],
  maxLevel: number,
  level: number,
  keys: Set<string>,
) {
  for (const node of nodes) {
    if (node.children?.length && level < maxLevel) {
      keys.add(node.key)
      collectExpandedKeysByLevel(node.children, maxLevel, level + 1, keys)
    }
  }
}

function buildInitialExpandedKeys<T>(
  data: TreeNode<T>[],
  defaultExpandedKeys: string[] | undefined,
  defaultExpandLevel: number | undefined,
) {
  const keys = new Set(defaultExpandedKeys ?? [])

  if ((defaultExpandLevel ?? 0) > 0) {
    collectExpandedKeysByLevel(data, defaultExpandLevel ?? 0, 0, keys)
  }

  return [...keys]
}

function flattenVisibleNodes<T>(
  nodes: TreeNode<T>[],
  expandedKeySet: Set<string>,
  level = 0,
): VisibleTreeNode<T>[] {
  const result: VisibleTreeNode<T>[] = []

  for (const node of nodes) {
    const isLeaf = !node.children?.length
    const isExpanded = !isLeaf && expandedKeySet.has(node.key)

    result.push({
      node,
      level,
      isLeaf,
      isExpanded,
    })

    if (node.children?.length && isExpanded) {
      result.push(...flattenVisibleNodes(node.children, expandedKeySet, level + 1))
    }
  }

  return result
}

const TreeRow = React.memo(function TreeRowInner<T>({
  node,
  level,
  indent,
  isExpanded,
  isSelected,
  isFocused,
  renderNode,
  onToggleExpand,
  onSelect,
  onKeyDown,
  registerRow,
  children,
}: TreeRowProps<T>) {
  const isLeaf = !node.children?.length

  return (
    <div className={styles.node}>
      <div
        ref={(element) => registerRow(node.key, element)}
        role="treeitem"
        aria-expanded={isLeaf ? undefined : isExpanded}
        aria-selected={isSelected || undefined}
        tabIndex={isFocused ? 0 : -1}
        className={cn(styles.row, "cursor-pointer")}
        style={{ paddingLeft: `${level * indent}px` }}
        onClick={() => onSelect?.(node)}
        onKeyDown={(event) => onKeyDown(event, node)}
      >
        {renderNode({
          node,
          level,
          isExpanded,
          isLeaf,
          isSelected,
          toggleExpand: () => onToggleExpand(node.key),
        })}
      </div>
      {!isLeaf && isExpanded && (
        <div role="group" className={styles.children}>
          {children}
        </div>
      )}
    </div>
  )
}, areTreeRowPropsEqual) as <T>(props: TreeRowProps<T>) => React.ReactElement

function areTreeRowPropsEqual<T>(prev: TreeRowProps<T>, next: TreeRowProps<T>) {
  return (
    prev.node === next.node &&
    prev.level === next.level &&
    prev.indent === next.indent &&
    prev.isExpanded === next.isExpanded &&
    prev.isSelected === next.isSelected &&
    prev.isFocused === next.isFocused &&
    prev.renderNode === next.renderNode &&
    prev.children === next.children
  )
}

export function Tree<T = unknown>({
  data,
  expandedKeys,
  defaultExpandedKeys,
  defaultExpandLevel = 0,
  onExpandedKeysChange,
  selectedKey,
  onSelect,
  renderNode,
  className,
  indent = 16,
  indentGuides = false,
  "aria-label": ariaLabel = "Tree",
}: TreeProps<T>) {
  const isExpandedControlled = expandedKeys !== undefined
  const [internalExpandedKeys, setInternalExpandedKeys] = React.useState<string[]>(() =>
    buildInitialExpandedKeys(data, defaultExpandedKeys, defaultExpandLevel),
  )

  const currentExpandedKeys = isExpandedControlled
    ? expandedKeys
    : internalExpandedKeys

  const expandedKeySet = React.useMemo(
    () => new Set(currentExpandedKeys),
    [currentExpandedKeys],
  )

  const visibleNodes = React.useMemo(
    () => flattenVisibleNodes(data, expandedKeySet),
    [data, expandedKeySet],
  )

  const rowRefs = React.useRef(new Map<string, HTMLDivElement | null>())
  const [focusedKey, setFocusedKey] = React.useState<string | null>(selectedKey ?? null)

  React.useEffect(() => {
    if (selectedKey) {
      setFocusedKey(selectedKey)
      return
    }

    if (!focusedKey && visibleNodes.length > 0) {
      setFocusedKey(visibleNodes[0]!.node.key)
    }
  }, [focusedKey, selectedKey, visibleNodes])

  const updateExpandedKeys = React.useCallback(
    (nextKeys: string[]) => {
      if (!isExpandedControlled) {
        setInternalExpandedKeys(nextKeys)
      }
      onExpandedKeysChange?.(nextKeys)
    },
    [isExpandedControlled, onExpandedKeysChange],
  )

  const toggleExpand = React.useCallback(
    (nodeKey: string) => {
      const next = new Set(currentExpandedKeys)

      if (next.has(nodeKey)) {
        next.delete(nodeKey)
      } else {
        next.add(nodeKey)
      }

      updateExpandedKeys([...next])
    },
    [currentExpandedKeys, updateExpandedKeys],
  )

  const focusNode = React.useCallback((nodeKey: string) => {
    setFocusedKey(nodeKey)
    requestAnimationFrame(() => {
      rowRefs.current.get(nodeKey)?.focus()
    })
  }, [])

  const handleKeyDown = React.useCallback(
    (event: React.KeyboardEvent<HTMLDivElement>, node: TreeNode<T>) => {
      const currentIndex = visibleNodes.findIndex((item) => item.node.key === node.key)
      const current = visibleNodes[currentIndex]

      if (!current) return

      if (event.key === "ArrowDown") {
        event.preventDefault()
        const next = visibleNodes[currentIndex + 1]
        if (next) focusNode(next.node.key)
        return
      }

      if (event.key === "ArrowUp") {
        event.preventDefault()
        const prev = visibleNodes[currentIndex - 1]
        if (prev) focusNode(prev.node.key)
        return
      }

      if (event.key === "ArrowRight" && !current.isLeaf && !current.isExpanded) {
        event.preventDefault()
        toggleExpand(node.key)
        return
      }

      if (event.key === "ArrowLeft" && !current.isLeaf && current.isExpanded) {
        event.preventDefault()
        toggleExpand(node.key)
        return
      }

      if (event.key === "Enter" || event.key === " ") {
        event.preventDefault()
        onSelect?.(node)
      }
    },
    [focusNode, onSelect, toggleExpand, visibleNodes],
  )

  const registerRow = React.useCallback((nodeKey: string, element: HTMLDivElement | null) => {
    rowRefs.current.set(nodeKey, element)
  }, [])

  function renderTreeNode(node: TreeNode<T>, level: number): React.ReactElement {
    const isExpanded = expandedKeySet.has(node.key)
    const isSelected = selectedKey === node.key
    const isFocused = focusedKey === node.key

    return (
      <TreeRow
        key={node.key}
        node={node}
        level={level}
        indent={indent}
        isExpanded={isExpanded}
        isSelected={isSelected}
        isFocused={isFocused}
        renderNode={renderNode}
        onToggleExpand={toggleExpand}
        onSelect={onSelect}
        onKeyDown={handleKeyDown}
        registerRow={registerRow}
      >
        {node.children?.map((child) => renderTreeNode(child, level + 1))}
      </TreeRow>
    )
  }

  return (
    <div className={cn(styles.root, indentGuides && styles.guides, className)}>
      <div className={styles.viewport} role="tree" aria-label={ariaLabel}>
        <div className={styles.list}>{data.map((node) => renderTreeNode(node, 0))}</div>
      </div>
    </div>
  )
}

export type { TreeNode, TreeProps, TreeRenderContext } from "./types"
