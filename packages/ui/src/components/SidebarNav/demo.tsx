"use client"

import * as React from "react"
import {
  BookOpen,
  Boxes,
  Database,
  FileText,
  FolderKanban,
  LayoutDashboard,
  Settings,
  Users,
} from "lucide-react"
import { Button } from "@workspace/ui/components/button"
import { SidebarNav } from "./index"
import type { NavItem } from "./types"

const demoItems: NavItem[] = [
  {
    key: "dashboard",
    label: "总览",
    icon: LayoutDashboard,
    children: [
      { key: "dashboard-overview", label: "数据总览", icon: FileText },
      { key: "dashboard-reports", label: "运营报表", icon: BookOpen },
    ],
  },
  {
    key: "system",
    label: "系统设计",
    icon: Boxes,
    children: [
      {
        key: "system-components",
        label: "组件系统",
        icon: FolderKanban,
        children: [
          { key: "system-components-tree", label: "Tree 规范", icon: FileText },
          { key: "system-components-sidebar", label: "SidebarNav 规范", icon: FileText },
        ],
      },
      { key: "system-data", label: "数据模型", icon: Database },
    ],
  },
  {
    key: "team",
    label: "团队协作",
    icon: Users,
    children: [
      { key: "team-members", label: "成员管理", icon: Users },
      { key: "team-settings", label: "权限设置", icon: Settings },
    ],
  },
]

export function SidebarNavDemo() {
  const [collapsed, setCollapsed] = React.useState(false)
  const [selectedKey, setSelectedKey] = React.useState("system-components-sidebar")

  return (
    <div className="flex h-[520px] gap-4 rounded-2xl border bg-background p-4">
      <div className="flex h-full w-[280px] min-w-0">
        <SidebarNav
          items={demoItems}
          collapsed={collapsed}
          onCollapsedChange={setCollapsed}
          selectedKey={selectedKey}
          onSelect={(item) => setSelectedKey(item.key)}
          expandedWidth={220}
          collapsedWidth={64}
          className="rounded-2xl border bg-background"
        />
      </div>
      <div className="flex flex-1 flex-col rounded-2xl border p-4">
        <div className="mb-4 flex items-center justify-between">
          <div>
            <h3 className="text-base font-medium">SidebarNav Demo</h3>
            <p className="text-sm text-muted-foreground">当前选中：{selectedKey}</p>
          </div>
          <Button variant="outline" onClick={() => setCollapsed((value) => !value)}>
            {collapsed ? "展开导航" : "收起导航"}
          </Button>
        </div>
        <div className="flex-1 rounded-xl bg-muted/40 p-4 text-sm text-muted-foreground">
          这里是业务内容区域，用于观察侧边栏在展开 / 收起之间切换时的布局变化。
        </div>
      </div>
    </div>
  )
}
