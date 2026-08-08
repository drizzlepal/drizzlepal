"use client"

import * as React from "react"
import {
  autoUpdate,
  flip,
  FloatingPortal,
  offset,
  shift,
  useFloating,
} from "@floating-ui/react"
import { ChevronRight, PanelLeftClose, PanelLeftOpen } from "lucide-react"
import { Button } from "@workspace/ui/components/button"
import { Tooltip, TooltipContent, TooltipTrigger } from "@workspace/ui/components/tooltip"
import { Tree } from "@workspace/ui/components/Tree"
import type { TreeNode } from "@workspace/ui/components/Tree"
import { cn } from "@workspace/ui/lib/utils"
import styles from "./styles.module.css"
import type { NavItem, SidebarNavProps } from "./types"

function toTreeData(items: NavItem[]): TreeNode<NavItem>[] {
  return items.map((item) => ({
    key: item.key,
    data: item,
    children: item.children ? toTreeData(item.children) : undefined,
  }))
}

function findAncestorKeys(items: NavItem[], targetKey: string | undefined): string[] {
  if (!targetKey) return []

  const walk = (nodes: NavItem[], parents: string[]): string[] | null => {
    for (const node of nodes) {
      if (node.key === targetKey) return parents
      if (node.children?.length) {
        const result = walk(node.children, [...parents, node.key])
        if (result) return result
      }
    }

    return null
  }

  return walk(items, []) ?? []
}

interface CascadeFlyoutProps {
  items: NavItem[]
  anchorEl: HTMLElement | null
  parentPath: string[]
  openPath: string[]
  selectedKey?: string
  ancestorKeySet: Set<string>
  clearCloseTimer: () => void
  schedulePathUpdate: (nextPath: string[]) => void
  setOpenPath: React.Dispatch<React.SetStateAction<string[]>>
  onSelect?: (item: NavItem) => void
}

function CascadeFlyout({
  items,
  anchorEl,
  parentPath,
  openPath,
  selectedKey,
  ancestorKeySet,
  clearCloseTimer,
  schedulePathUpdate,
  setOpenPath,
  onSelect,
}: CascadeFlyoutProps) {
  const depth = parentPath.length
  const open = Boolean(anchorEl)
  const [activeChildAnchor, setActiveChildAnchor] = React.useState<HTMLElement | null>(null)
  const [activeChildItem, setActiveChildItem] = React.useState<NavItem | null>(null)

  const { refs, floatingStyles } = useFloating({
    open,
    placement: "right-start",
    middleware: [
      offset(8),
      flip({ fallbackPlacements: ["left-start", "right-end", "left-end"] }),
      shift({ padding: 8 }),
    ],
    whileElementsMounted: autoUpdate,
  })

  const setFloatingRef = React.useCallback(
    (element: HTMLDivElement | null) => {
      refs.setFloating(element)
    },
    [refs],
  )

  React.useEffect(() => {
    refs.setReference(anchorEl)
  }, [anchorEl, refs])

  if (!open || !anchorEl) return null

  return (
    <FloatingPortal>
      <div
        ref={setFloatingRef}
        style={floatingStyles}
        className={styles.flyout}
        onMouseEnter={clearCloseTimer}
        onMouseLeave={() => schedulePathUpdate(parentPath)}
      >
        <Tree
          data={toTreeData(items)}
          selectedKey={selectedKey}
          onSelect={(node) => {
            const item = node.data
            if (!item || item.children?.length) return
            onSelect?.(item)
            setOpenPath([])
          }}
          indent={0}
          renderNode={({ node, isSelected }) => {
            const item = node.data!
            const hasChildren = Boolean(item.children?.length)
            const isAncestor = ancestorKeySet.has(item.key)
            const isActiveBranch = openPath[depth] === item.key
            const Icon = item.icon

            return (
              <div
                className={cn(
                  "flex min-h-(--control-h-md) w-full min-w-0 cursor-pointer items-center gap-2 rounded-lg px-3 py-2 text-sm transition-colors",
                  isSelected
                    ? "bg-accent text-accent-foreground"
                    : isActiveBranch || isAncestor
                      ? "bg-accent/60 text-foreground"
                      : "hover:bg-accent/50",
                )}
                onMouseEnter={(event) => {
                  clearCloseTimer()
                  if (hasChildren) {
                    setActiveChildItem(item)
                    setActiveChildAnchor(event.currentTarget)
                    setOpenPath([...parentPath, item.key])
                  } else {
                    setActiveChildItem(null)
                    setActiveChildAnchor(null)
                    setOpenPath(parentPath)
                  }
                }}
                onMouseLeave={() => {
                  if (hasChildren) {
                    schedulePathUpdate(parentPath)
                  }
                }}
              >
                <Icon size={16} />
                <span className="min-w-0 flex-1 truncate">{item.label}</span>
                {hasChildren && <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground" />}
              </div>
            )
          }}
        />

        {activeChildItem?.children?.length && openPath[depth] === activeChildItem.key && (
          <CascadeFlyout
            items={activeChildItem.children}
            anchorEl={activeChildAnchor}
            parentPath={[...parentPath, activeChildItem.key]}
            openPath={openPath}
            selectedKey={selectedKey}
            ancestorKeySet={ancestorKeySet}
            clearCloseTimer={clearCloseTimer}
            schedulePathUpdate={schedulePathUpdate}
            setOpenPath={setOpenPath}
            onSelect={onSelect}
          />
        )}
      </div>
    </FloatingPortal>
  )
}

export function SidebarNav({
  items,
  collapsed,
  defaultCollapsed = false,
  onCollapsedChange,
  selectedKey,
  onSelect,
  brand,
  header,
  footer,
  children,
  expandedWidth = 220,
  collapsedWidth = 64,
  className,
}: SidebarNavProps) {
  const isCollapsedControlled = collapsed !== undefined
  const [internalCollapsed, setInternalCollapsed] = React.useState(defaultCollapsed)
  const [openPath, setOpenPath] = React.useState<string[]>([])
  const closeTimerRef = React.useRef<number | null>(null)
  const [activeRootAnchor, setActiveRootAnchor] = React.useState<HTMLElement | null>(null)
  const [activeRootItem, setActiveRootItem] = React.useState<NavItem | null>(null)

  const isCollapsed = isCollapsedControlled ? collapsed : internalCollapsed
  const ancestorKeys = React.useMemo(() => findAncestorKeys(items, selectedKey), [items, selectedKey])
  const ancestorKeySet = React.useMemo(() => new Set(ancestorKeys), [ancestorKeys])

  const setCollapsedState = React.useCallback(
    (next: boolean) => {
      if (!isCollapsedControlled) {
        setInternalCollapsed(next)
      }
      onCollapsedChange?.(next)
    },
    [isCollapsedControlled, onCollapsedChange],
  )

  const clearCloseTimer = React.useCallback(() => {
    if (closeTimerRef.current !== null) {
      window.clearTimeout(closeTimerRef.current)
      closeTimerRef.current = null
    }
  }, [])

  const schedulePathUpdate = React.useCallback(
    (nextPath: string[]) => {
      clearCloseTimer()
      closeTimerRef.current = window.setTimeout(() => {
        setOpenPath(nextPath)
      }, 150)
    },
    [clearCloseTimer],
  )

  React.useEffect(() => {
    if (!isCollapsed) {
      setOpenPath([])
    }
  }, [isCollapsed])

  React.useEffect(() => {
    return () => clearCloseTimer()
  }, [clearCloseTimer])

  const sidebarStyle = React.useMemo<React.CSSProperties>(() => {
    if (isCollapsed) {
      return {
        width: collapsedWidth,
        minWidth: collapsedWidth,
        maxWidth: collapsedWidth,
      }
    }

    return {
      width: "100%",
      minWidth: expandedWidth,
    }
  }, [collapsedWidth, expandedWidth, isCollapsed])

  const asideStyle = React.useMemo<React.CSSProperties>(
    () => ({
      width: isCollapsed ? collapsedWidth : expandedWidth,
      minWidth: isCollapsed ? collapsedWidth : expandedWidth,
      maxWidth: isCollapsed ? collapsedWidth : expandedWidth,
    }),
    [collapsedWidth, expandedWidth, isCollapsed],
  )

  const renderSidebar = (fullLayout: boolean) => (
    <div className={cn(styles.root, className)} style={sidebarStyle}>
      {fullLayout && brand && (
        <div className={cn(styles.header, isCollapsed && "justify-center")}>
          <div className={cn("min-w-0 truncate", !isCollapsed && "flex-1")}>
            {typeof brand === "function" ? brand(isCollapsed) : brand}
          </div>
        </div>
      )}

      <div className={styles.content}>
        {isCollapsed ? (
          <Tree
            data={toTreeData(items.map((item) => ({ ...item, children: undefined })))}
            selectedKey={ancestorKeys[0] ?? selectedKey}
            onSelect={(node) => {
              const item = node.data!
              if (!item.children?.length) {
                onSelect?.(item)
                setOpenPath([])
              }
            }}
            indent={0}
            renderNode={({ node, isSelected }) => {
              const item = node.data!
              const originalItem = items.find((entry) => entry.key === item.key) ?? item
              const Icon = originalItem.icon
              const hasChildren = Boolean(originalItem.children?.length)
              const isAncestor = ancestorKeySet.has(originalItem.key)

              const itemEl = (
                <div
                  className={cn(
                    "mx-auto flex min-h-(--control-h-md) w-(--control-h-md) cursor-pointer items-center justify-center rounded-xl transition-colors",
                    isSelected
                      ? "bg-accent text-accent-foreground"
                      : isAncestor
                        ? "bg-accent/60 text-foreground"
                        : "hover:bg-accent/50",
                  )}
                  onMouseEnter={(event) => {
                    clearCloseTimer()
                    if (hasChildren) {
                      setActiveRootItem(originalItem)
                      setActiveRootAnchor(event.currentTarget)
                      setOpenPath([originalItem.key])
                    } else {
                      setActiveRootItem(null)
                      setActiveRootAnchor(null)
                      setOpenPath([])
                    }
                  }}
                  onMouseLeave={() => {
                    if (hasChildren) {
                      schedulePathUpdate([])
                    }
                  }}
                >
                  <Icon size={18} />
                </div>
              )

              if (hasChildren) {
                return itemEl
              }

              return (
                <Tooltip>
                  <TooltipTrigger asChild>{itemEl}</TooltipTrigger>
                  <TooltipContent side="right" sideOffset={8}>
                    {originalItem.label}
                  </TooltipContent>
                </Tooltip>
              )
            }}
          />
        ) : (
          <Tree
            data={toTreeData(items)}
            selectedKey={selectedKey}
            defaultExpandLevel={1}
            defaultExpandedKeys={ancestorKeys}
            onSelect={(node) => {
              if (node.data) onSelect?.(node.data)
            }}
            renderNode={({ node, isExpanded, isLeaf, isSelected, toggleExpand }) => {
              const item = node.data!
              const Icon = item.icon
              const isAncestor = ancestorKeySet.has(item.key)

              return (
                <div
                  className={cn(
                    "flex min-h-(--control-h-md) w-full min-w-0 cursor-pointer items-center gap-2 rounded-xl px-3 py-2 text-sm transition-colors",
                    isSelected
                      ? "bg-accent text-accent-foreground"
                      : isAncestor
                        ? "bg-accent/60 text-foreground"
                        : "hover:bg-accent/50",
                  )}
                >
                  <Icon size={18} />
                  <span className="min-w-0 flex-1 truncate">{item.label}</span>
                  {!isLeaf && (
                    <button
                      type="button"
                      className="inline-flex h-6 w-6 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-accent"
                      onClick={(event) => {
                        event.stopPropagation()
                        toggleExpand()
                      }}
                      aria-label={isExpanded ? "收起" : "展开"}
                    >
                      <ChevronRight className={cn("h-4 w-4 transition-transform", isExpanded && "rotate-90")} />
                    </button>
                  )}
                </div>
              )
            }}
          />
        )}
      </div>

      {!fullLayout && (
        <div className={styles.footer}>
          <Button
            variant="ghost"
            className={cn("w-full justify-start", isCollapsed && "justify-center px-0")}
            onClick={() => setCollapsedState(!isCollapsed)}
          >
            {isCollapsed ? <PanelLeftOpen size={18} /> : <PanelLeftClose size={18} />}
            {!isCollapsed && <span>收起导航</span>}
          </Button>
        </div>
      )}

      {isCollapsed && activeRootItem?.children?.length && openPath[0] === activeRootItem.key && (
        <CascadeFlyout
          items={activeRootItem.children}
          anchorEl={activeRootAnchor}
          parentPath={[activeRootItem.key]}
          openPath={openPath}
          selectedKey={selectedKey}
          ancestorKeySet={ancestorKeySet}
          clearCloseTimer={clearCloseTimer}
          schedulePathUpdate={schedulePathUpdate}
          setOpenPath={setOpenPath}
          onSelect={onSelect}
        />
      )}
    </div>
  )

  if (children === undefined) {
    return renderSidebar(false)
  }

  return (
    <div className="flex h-full min-h-0 w-full overflow-hidden bg-(--bg)">
      <div className="shrink-0 border-border bg-card/50 backdrop-blur-xl" style={asideStyle}>
        {renderSidebar(true)}
      </div>
      <div className="flex min-w-0 flex-1 flex-col">
        {header && (
          <div className="flex h-16 shrink-0 items-center gap-2 border-border  px-4 backdrop-blur-xl">
            <Tooltip>
              <TooltipTrigger asChild>
                <Button
                  variant="outline"
                  size="icon"
                  onClick={() => setCollapsedState(!isCollapsed)}
                  aria-label={isCollapsed ? "展开导航" : "收起导航"}
                >
                  {isCollapsed ? <PanelLeftOpen size={18} /> : <PanelLeftClose size={18} />}
                </Button>
              </TooltipTrigger>
              <TooltipContent side="bottom" sideOffset={8}>
                {isCollapsed ? "展开侧边栏" : "收起侧边栏"}
              </TooltipContent>
            </Tooltip>
            <div className="min-w-0 flex-1">{header}</div>
          </div>
        )}
        <div className="flex min-h-0 flex-1 flex-col px-4 py-4">
          <div className="min-h-0 flex-1">{children}</div>
          {footer && (
            <div className="shrink-0 border-t border-border pt-4">{footer}</div>
          )}
        </div>
      </div>
    </div>
  )
}

export type { NavItem, SidebarNavProps } from "./types"
