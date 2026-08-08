"use client"

import * as React from "react"
import { ChevronRight, Folder, FileText } from "lucide-react"
import { Tree } from "./index"
import type { TreeNode } from "./types"

interface DemoData {
  label: string
  count?: number
  icon?: "folder" | "file"
}

const demoData: TreeNode<DemoData>[] = [
  {
    key: "workspace",
    data: { label: "工作区", count: 12, icon: "folder" },
    children: [
      {
        key: "workspace-design",
        data: { label: "设计系统", count: 4, icon: "folder" },
        children: [
          { key: "workspace-design-token", data: { label: "设计 Token", count: 2, icon: "file" } },
          { key: "workspace-design-component", data: { label: "组件规范", count: 8, icon: "file" } },
        ],
      },
      {
        key: "workspace-docs",
        data: { label: "文档站", count: 6, icon: "folder" },
        children: [
          { key: "workspace-docs-mdx", data: { label: "MDX 文档", count: 3, icon: "file" } },
        ],
      },
    ],
  },
]

export function TreeDemo() {
  const [selectedKey, setSelectedKey] = React.useState<string>("workspace-design-component")

  return (
    <div className="h-105 rounded-xl border bg-background p-3">
      <Tree
        data={demoData}
        selectedKey={selectedKey}
        defaultExpandLevel={2}
        onSelect={(node) => setSelectedKey(node.key)}
        renderNode={({ node, isExpanded, isLeaf, isSelected, toggleExpand }) => {
          const item = node.data
          const Icon = item?.icon === "file" ? FileText : Folder

          return (
            <div
              className={cn(
                "flex min-h-(--control-h-md) items-center gap-2 rounded-lg px-2 py-1.5 text-sm transition-colors",
                isSelected ? "bg-accent text-accent-foreground" : "hover:bg-accent/50",
              )}
            >
              <button
                type="button"
                className="inline-flex h-5 w-5 items-center justify-center rounded-sm hover:bg-accent"
                onClick={(event) => {
                  event.stopPropagation()
                  if (!isLeaf) toggleExpand()
                }}
              >
                {!isLeaf && <ChevronRight className={cn("h-4 w-4 transition-transform", isExpanded && "rotate-90")} />}
              </button>
              <Icon className="h-4 w-4 shrink-0" />
              <span className="flex-1 truncate">{item?.label ?? node.key}</span>
              {typeof item?.count === "number" && (
                <span className="rounded-full bg-muted px-2 py-0.5 text-xs text-muted-foreground">
                  {item.count}
                </span>
              )}
            </div>
          )
        }}
      />
    </div>
  )
}

function cn(...values: Array<string | false | null | undefined>) {
  return values.filter(Boolean).join(" ")
}
