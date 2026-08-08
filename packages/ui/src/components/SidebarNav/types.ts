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
  /** 非受控模式下的默认展开宽度，单位 rem。 */
  defaultWidth?: number
  /** 折叠态宽度，单位 rem。 */
  collapsedWidth?: number
  /** 展开态允许拖拽到的最大宽度，单位 rem；不传则不限制。 */
  maxWidth?: number
  className?: string
  /** 侧栏头部品牌区。仅完整布局（传入 children）时渲染。可传函数以根据收起状态渲染不同内容。 */
  brand?: React.ReactNode | ((collapsed: boolean) => React.ReactNode)
  /** 内容区头部。仅完整布局（传入 children）时渲染，收起/展开切换按钮由组件自动追加在头部右侧。 */
  header?: React.ReactNode
  /** 内容区尾部。仅完整布局（传入 children）时渲染，位于主内容区下方。 */
  footer?: React.ReactNode
  /** 右侧内容区。传入后 SidebarNav 渲染完整布局（左侧栏 + 内容区）。 */
  children?: React.ReactNode
}
