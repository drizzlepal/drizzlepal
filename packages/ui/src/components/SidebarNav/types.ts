import * as React from "react"

export interface NavItem {
  key: string
  label: string
  icon: React.ComponentType<{ size?: number }>
  href?: string
  children?: NavItem[]
}

export interface SidebarNavProps {
  items: NavItem[]
  collapsed?: boolean
  defaultCollapsed?: boolean
  onCollapsedChange?: (collapsed: boolean) => void
  selectedKey?: string
  onSelect?: (item: NavItem) => void
  expandedWidth?: number
  collapsedWidth?: number
  className?: string
  /** 右侧内容区。传入后 SidebarNav 渲染完整布局（左侧栏 + 内容区）。 */
  children?: React.ReactNode
}
