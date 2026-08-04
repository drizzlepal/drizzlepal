"use client";

import { useState, useEffect, useRef } from "react";
import { useSidebarContent } from "@/app/(dashboard)/layout";
import { SidebarTagTree } from "@/components/sidebar-tag-tree";

interface Tool {
  id: string;
  name: string;
  desc: string;
  icon: string;
  status: "active" | "disabled";
  meta: string;
  tagIds: string[];
}

const INITIAL_TOOLS: Tool[] = [
  { id: "t1", name: "智能助手", desc: "AI 驱动的日程建议与自动安排", icon: "🤖", status: "active", meta: "v2.3.1", tagIds: [] },
  { id: "t2", name: "数据导出", desc: "将日程导出为 CSV / Excel / PDF 格式", icon: "📊", status: "active", meta: "v1.0.5", tagIds: [] },
  { id: "t3", name: "邮件通知", desc: "通过邮件发送日程变更提醒", icon: "📧", status: "active", meta: "v2.0.0", tagIds: [] },
  { id: "t4", name: "日历同步", desc: "同步至 Google Calendar / Outlook / iCal", icon: "📅", status: "disabled", meta: "v1.3.2", tagIds: [] },
  { id: "t5", name: "团队协作", desc: "共享日程、分配任务、实时协作", icon: "👥", status: "active", meta: "v3.0.1", tagIds: [] },
  { id: "t6", name: "报表分析", desc: "日程统计与效率分析报表", icon: "📈", status: "disabled", meta: "v0.9.0", tagIds: [] },
  { id: "t7", name: "快捷指令", desc: "自定义快捷指令与自动化脚本", icon: "⚡", status: "active", meta: "v1.0.2", tagIds: [] },
  { id: "t8", name: "标签管理", desc: "批量编辑日程标签与分类", icon: "🏷️", status: "active", meta: "v1.1.0", tagIds: [] },
  { id: "t9", name: "全文检索", desc: "跨日程、明细、附件的快速搜索", icon: "🔍", status: "active", meta: "v2.1.0", tagIds: [] },
  { id: "t10", name: "导入工具", desc: "从其他日历平台导入历史数据", icon: "📥", status: "disabled", meta: "v0.5.0", tagIds: [] },
];

export default function ToolsPage() {
  const [tools, setTools] = useState<Tool[]>(INITIAL_TOOLS);
  const selectedTagIdRef = useRef<string | undefined>(undefined);
  const { setSidebarContent } = useSidebarContent();

  useEffect(() => {
    setSidebarContent(
      <SidebarTagTree
        selectedTagId={selectedTagIdRef.current}
        onTagSelect={(id) => { selectedTagIdRef.current = id; }}
      />,
    );
    return () => setSidebarContent(null);
  }, [setSidebarContent]);

  const toggleStatus = (id: string) => {
    setTools((prev) =>
      prev.map((t) =>
        t.id === id
          ? { ...t, status: t.status === "active" ? "disabled" : "active" }
          : t,
      ),
    );
  };

  const deleteTool = (id: string) => {
    setTools((prev) => prev.filter((t) => t.id !== id));
  };

  return (
    <div className="tools-view">
      <div className="tools-header">
        <h2>工具管理</h2>
        <div className="tools-header-actions">
          <button
            className="neu-icon-btn"
            onClick={() => {
              const name = prompt("工具名称：");
              if (!name?.trim()) return;
              setTools((prev) => [
                ...prev,
                { id: `t${Date.now()}`, name: name.trim(), desc: "", icon: "🔧", status: "active", meta: "v1.0.0", tagIds: [] },
              ]);
            }}
            title="新建工具"
          >
            ＋
          </button>
        </div>
      </div>
      <div className="tools-grid">
        {tools.map((tool) => {
          const isActive = tool.status === "active";
          return (
            <div key={tool.id} className="tool-card">
              <div className="tool-card-actions">
                <button
                  className="tool-card-act-btn"
                  onClick={(e) => { e.stopPropagation(); toggleStatus(tool.id); }}
                  title={isActive ? "停用" : "启用"}
                >
                  {isActive ? "⏸" : "▶"}
                </button>
                <button
                  className="tool-card-act-btn"
                  onClick={(e) => {
                    e.stopPropagation();
                    const name = prompt("修改名称：", tool.name);
                    if (name?.trim()) {
                      setTools((prev) =>
                        prev.map((t) => t.id === tool.id ? { ...t, name: name.trim() } : t),
                      );
                    }
                  }}
                  title="编辑"
                >
                  ✎
                </button>
                <button
                  className="tool-card-act-btn"
                  onClick={(e) => {
                    e.stopPropagation();
                    if (confirm(`确定删除「${tool.name}」？`)) deleteTool(tool.id);
                  }}
                  title="删除"
                >
                  ✕
                </button>
              </div>
              <div className={`tool-card-icon${isActive ? " fill-icon" : ""}`}>
                {tool.icon}
              </div>
              <div className="tool-card-name">{tool.name}</div>
              <div className="tool-card-desc">{tool.desc}</div>
              <div className="tool-card-meta">
                <span className={`tool-card-status ${tool.status}`}>
                  {isActive ? "已启用" : "已停用"}
                </span>
                <span style={{ fontSize: 11, color: "var(--text-muted)" }}>
                  {tool.meta}
                </span>
              </div>
            </div>
          );
        })}
        {tools.length === 0 && (
          <div className="tool-empty-state">
            <div className="tool-empty-state-icon">🔧</div>
            <span>暂无工具，点击右上角 ＋ 新建</span>
          </div>
        )}
      </div>
    </div>
  );
}
