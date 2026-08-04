"use client";

import { useState, useRef, useEffect } from "react";
import { useSidebarContent } from "@/app/(dashboard)/layout";
import { TreeView, type TreeNode } from "@workspace/ui/components/tree-view";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { BrowserTabs } from "@workspace/ui/components/browser-tabs";
import { TransferSelectModal } from "@workspace/ui/components/transfer-select-modal";
import { TagBadge } from "@workspace/ui/components/tag-badge";
import { ThemeToggle } from "@workspace/ui/components/theme-toggle";
import { ResizableSidebar } from "@workspace/ui/components/resizable-sidebar";
import { FileText, Settings, User } from "lucide-react";

function PropTable({ rows }: { rows: { name: string; type: string; default?: string; description: string }[] }) {
  return (
    <div style={{ marginTop: 16, overflowX: "auto" }}>
      <table style={{ width: "100%", borderCollapse: "collapse", fontSize: 12, color: "var(--text-muted)" }}>
        <thead>
          <tr style={{ borderBottom: "1px solid var(--neu-border)" }}>
            <th style={{ textAlign: "left", padding: "6px 10px", fontWeight: 600, color: "var(--text)" }}>Prop</th>
            <th style={{ textAlign: "left", padding: "6px 10px", fontWeight: 600, color: "var(--text)" }}>Type</th>
            <th style={{ textAlign: "left", padding: "6px 10px", fontWeight: 600, color: "var(--text)" }}>Default</th>
            <th style={{ textAlign: "left", padding: "6px 10px", fontWeight: 600, color: "var(--text)" }}>Description</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.name} style={{ borderBottom: "1px solid var(--neu-border)" }}>
              <td style={{ padding: "6px 10px", fontFamily: "monospace", color: "var(--text)" }}>{r.name}</td>
              <td style={{ padding: "6px 10px", fontFamily: "monospace" }}>{r.type}</td>
              <td style={{ padding: "6px 10px", fontFamily: "monospace" }}>{r.default || "—"}</td>
              <td style={{ padding: "6px 10px" }}>{r.description}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

const sections = [
  { id: "card", label: "卡片 Card" },
  { id: "button", label: "按钮 Button" },
  { id: "inset", label: "凹陷 / 输入框" },
  { id: "modal", label: "模态框 Modal" },
  { id: "drawer", label: "抽屉 Drawer" },
  { id: "view-switcher", label: "视图切换" },
  { id: "schedule-card", label: "日程卡片" },
  { id: "badges", label: "状态徽标 / 标签" },
  { id: "tree-view", label: "树形视图 TreeView" },
  { id: "tool-card-shell", label: "工具卡片 ToolCardShell" },
  { id: "browser-tabs", label: "浏览器标签 BrowserTabs" },
  { id: "transfer-modal", label: "穿梭框 TransferSelectModal" },
  { id: "tag-badge", label: "标签徽标 TagBadge" },
  { id: "theme-toggle", label: "主题切换 ThemeToggle" },
  { id: "resizable-sidebar", label: "可调侧栏 ResizableSidebar" },
];

function SidebarNav({
  activeSection,
  onNavigate,
}: {
  activeSection: string;
  onNavigate: (id: string) => void;
}) {
  return (
    <div style={{ padding: "16px 12px", display: "flex", flexDirection: "column", gap: 2 }}>
      <div style={{ fontSize: 11, fontWeight: 700, color: "var(--text-muted)", textTransform: "uppercase", letterSpacing: "0.08em", marginBottom: 10, padding: "0 8px" }}>
        UI 组件
      </div>
      {sections.map((s) => (
        <button
          key={s.id}
          onClick={() => onNavigate(s.id)}
          style={{
            display: "block", width: "100%", textAlign: "left",
            padding: "7px 10px", borderRadius: "var(--neu-radius-sm)",
            border: "none", fontSize: 12, fontWeight: 500, cursor: "pointer",
            fontFamily: "inherit", lineHeight: 1.4,
            background: activeSection === s.id ? "var(--neu-white)" : "transparent",
            color: activeSection === s.id ? "var(--text)" : "var(--text-muted)",
            boxShadow: activeSection === s.id ? "var(--shadow-drop), var(--shadow-inner)" : "none",
            transition: "all 0.2s",
          }}
        >
          {s.label}
        </button>
      ))}
    </div>
  );
}

function CodeBlock({ code }: { code: string }) {
  return (
    <pre style={{
      background: "var(--bg)", borderRadius: "var(--neu-radius-sm)",
      padding: "14px 16px", fontSize: 13, lineHeight: 1.6,
      overflowX: "auto", color: "var(--text-muted)",
      boxShadow: "var(--shadow-press)", marginTop: 12,
    }}>
      <code>{code}</code>
    </pre>
  );
}

export default function UiComponentsPage() {
  const { setSidebarContent } = useSidebarContent();
  const [activeSection, setActiveSection] = useState(sections[0]!.id);
  const [modalOpen, setModalOpen] = useState(false);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [vsActive, setVsActive] = useState(0);
  const [browserTab, setBrowserTab] = useState("files");
  const [transferOpen, setTransferOpen] = useState(false);
  const [transferVals, setTransferVals] = useState<string[]>(["1"]);
  const sectionRefs = useRef<Record<string, HTMLDivElement | null>>({});

  const scrollTo = (id: string) => {
    setActiveSection(id);
    sectionRefs.current[id]?.scrollIntoView({ behavior: "smooth" });
  };

  useEffect(() => {
    setSidebarContent(<SidebarNav activeSection={activeSection} onNavigate={scrollTo} />);
    return () => setSidebarContent(null);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [setSidebarContent, activeSection]);

  useEffect(() => {
    const observer = new IntersectionObserver(
      (entries) => {
        for (const e of entries) {
          if (e.isIntersecting) setActiveSection(e.target.id);
        }
      },
      { rootMargin: "-80px 0px -60% 0px" }
    );
    for (const s of sections) {
      const el = sectionRefs.current[s.id];
      if (el) observer.observe(el);
    }
    return () => observer.disconnect();
  }, []);

  return (
    <div className="permission-view" style={{ padding: "24px 28px" }}>
      <h1 style={{ fontSize: 20, fontWeight: 700, color: "var(--text)", marginBottom: 24 }}>UI 组件文档</h1>

      <div style={{ display: "flex", flexDirection: "column", gap: 36 }}>

        {/* ===== Card ===== */}
        <div ref={(el) => { sectionRefs.current.card = el; }} id="card">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>卡片 Card</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            基础 Neumorphism 卡片，具有凸起阴影、hover 抬起、click 按下效果。使用 <code>.neu-card</code> 类。
          </p>
          <div className="neu-card" style={{ padding: "24px 28px", maxWidth: 400 }}>
            <div style={{ fontSize: 15, fontWeight: 600, color: "var(--text)", marginBottom: 6 }}>卡片标题</div>
            <div style={{ fontSize: 13, color: "var(--text-muted)", lineHeight: 1.5 }}>
              这是一段卡片内容。Neumorphism 风格的卡片带有内外阴影，hover 时抬起 4px，点击时按下缩放。
            </div>
          </div>
          <CodeBlock code={`<div className="neu-card" style={{ padding: "24px 28px" }}>
  <div>卡片标题</div>
  <div>卡片内容...</div>
</div>`} />
          <PropTable rows={[
            { name: "className", type: "string", description: "CSS 类名" },
            { name: "style", type: "React.CSSProperties", description: "内联样式" },
            { name: "children", type: "ReactNode", description: "卡片内容" },
          ]} />
        </div>

        {/* ===== Button ===== */}
        <div ref={(el) => { sectionRefs.current.button = el; }} id="button">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>按钮 Button</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            图标按钮 <code>.neu-icon-btn</code>、主色按钮 <code>.modal-btn-primary</code>、次要按钮 <code>.modal-btn-secondary</code>。
          </p>
          <div style={{ display: "flex", gap: 12, alignItems: "center" }}>
            <button className="neu-icon-btn" title="图标按钮">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>
              </svg>
            </button>
            <button className="modal-btn modal-btn-primary">主要操作</button>
            <button className="modal-btn modal-btn-secondary">取消</button>
            <button className="modal-btn modal-btn-danger">删除</button>
          </div>
          <CodeBlock code={`<button className="neu-icon-btn"><!-- icon --></button>
<button className="modal-btn modal-btn-primary">主要操作</button>
<button className="modal-btn modal-btn-secondary">取消</button>
<button className="modal-btn modal-btn-danger">删除</button>`} />
          <PropTable rows={[
            { name: "neu-icon-btn", type: "class", description: "圆形图标按钮，带凸起阴影" },
            { name: "modal-btn-primary", type: "class", description: "主色按钮（蓝色）" },
            { name: "modal-btn-secondary", type: "class", description: "次要按钮" },
            { name: "modal-btn-danger", type: "class", description: "危险操作按钮（红色）" },
          ]} />
        </div>

        {/* ===== Inset / Input ===== */}
        <div ref={(el) => { sectionRefs.current.inset = el; }} id="inset">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>凹陷表面 / 输入框</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            凹陷表面使用 <code>.neu-inset</code>，输入框使用 <code>.modal-input</code>。
          </p>
          <div className="neu-inset" style={{ padding: "16px 18px", maxWidth: 360, display: "flex", flexDirection: "column", gap: 10 }}>
            <input className="modal-input" placeholder="请输入文本..." defaultValue="示例文本" />
            <input className="modal-input" placeholder="占位符文本" />
            <textarea className="modal-input" placeholder="多行输入..." rows={3} style={{ resize: "vertical", fontFamily: "inherit" }} />
          </div>
          <CodeBlock code={`<div className="neu-inset" style={{ padding: "16px 18px" }}>
  <input className="modal-input" placeholder="请输入文本..." />
  <textarea className="modal-input" placeholder="多行输入..." rows={3} />
</div>`} />
          <PropTable rows={[
            { name: "neu-inset", type: "class", description: "凹陷表面容器" },
            { name: "modal-input", type: "class", description: "文本输入框 / 文本域" },
          ]} />
        </div>

        {/* ===== Modal ===== */}
        <div ref={(el) => { sectionRefs.current.modal = el; }} id="modal">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>模态框 Modal</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            模态框使用 <code>.modal-overlay</code> + <code>.modal-box</code>，配合 <code>.modal-field</code> 布局和 <code>.modal-btn*</code> 按钮。
          </p>
          <button className="modal-btn modal-btn-primary" onClick={() => setModalOpen(true)}>打开模态框</button>
          {modalOpen && (
            <div className="modal-overlay open" onClick={() => setModalOpen(false)}>
              <div className="modal-box" onClick={(e) => e.stopPropagation()}>
                <div className="modal-title">示例模态框</div>
                <div className="modal-field">
                  <label className="modal-label">名称</label>
                  <input className="modal-input" placeholder="请输入名称" autoFocus />
                </div>
                <div className="modal-field">
                  <label className="modal-label">描述</label>
                  <textarea className="modal-input" placeholder="请输入描述" rows={3} style={{ fontFamily: "inherit" }} />
                </div>
                <div className="modal-actions">
                  <button className="modal-btn modal-btn-secondary" onClick={() => setModalOpen(false)}>取消</button>
                  <button className="modal-btn modal-btn-primary">确认</button>
                </div>
              </div>
            </div>
          )}
          <CodeBlock code={`<div className="modal-overlay open" onClick={closeModal}>
  <div className="modal-box" onClick={(e) => e.stopPropagation()}>
    <div className="modal-title">标题</div>
    <div className="modal-field">
      <label className="modal-label">名称</label>
      <input className="modal-input" />
    </div>
    <div className="modal-actions">
      <button className="modal-btn modal-btn-secondary">取消</button>
      <button className="modal-btn modal-btn-primary">确认</button>
    </div>
  </div>
</div>`} />
          <PropTable rows={[
            { name: "modal-overlay", type: "class", description: "半透明遮罩" },
            { name: "modal-box", type: "class", description: "模态框主体" },
            { name: "modal-title", type: "class", description: "标题文本" },
            { name: "modal-field", type: "class", description: "表单字段容器" },
            { name: "modal-label", type: "class", description: "字段标签" },
            { name: "modal-actions", type: "class", description: "按钮操作区" },
          ]} />
        </div>

        {/* ===== Drawer ===== */}
        <div ref={(el) => { sectionRefs.current.drawer = el; }} id="drawer">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>抽屉 Drawer</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            右侧抽屉面板，使用 <code>.drawer-overlay</code> + <code>.right-drawer</code>。
          </p>
          <button className="modal-btn modal-btn-primary" onClick={() => setDrawerOpen(true)}>打开抽屉</button>
          {drawerOpen && (
            <>
              <div className="drawer-overlay open" onClick={() => setDrawerOpen(false)} />
              <div className="right-drawer" style={{ animation: "slideIn 0.3s ease" }}>
                <div className="right-drawer-head">
                  <h4>抽屉标题 <span>副标题</span></h4>
                  <button className="right-drawer-close" onClick={() => setDrawerOpen(false)}>✕</button>
                </div>
                <div style={{ flex: 1, padding: "20px 24px", color: "var(--text-muted)", fontSize: 13, lineHeight: 1.6 }}>
                  抽屉内容区域。可以放置表单、详情列表等。
                </div>
              </div>
            </>
          )}
          <style>{`@keyframes slideIn { from { transform: translateX(100%); } to { transform: translateX(0); } }`}</style>
          <CodeBlock code={`<>
  <div className="drawer-overlay open" onClick={close} />
  <div className="right-drawer">
    <div className="right-drawer-head">
      <h4>标题 <span>副标题</span></h4>
      <button className="right-drawer-close" onClick={close}>✕</button>
    </div>
    <div style={{ flex: 1, padding: "20px 24px" }}>
      内容...
    </div>
  </div>
</>`} />
          <PropTable rows={[
            { name: "drawer-overlay", type: "class", description: "半透明遮罩" },
            { name: "right-drawer", type: "class", description: "右侧抽屉面板" },
            { name: "right-drawer-head", type: "class", description: "抽屉头部" },
            { name: "right-drawer-close", type: "class", description: "关闭按钮" },
          ]} />
        </div>

        {/* ===== View Switcher ===== */}
        <div ref={(el) => { sectionRefs.current["view-switcher"] = el; }} id="view-switcher">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>视图切换 View Switcher</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            分段选择器，使用 <code>.view-switcher</code> + <code>.view-tab</code> + <code>.view-indicator</code>。
          </p>
          <div className="view-switcher">
            {["日", "周", "月", "时间线"].map((label, i) => (
              <button
                key={label}
                className={`view-tab${vsActive === i ? " active" : ""}`}
                onClick={() => setVsActive(i)}
                style={{ fontFamily: "inherit" }}
              >
                {label}
              </button>
            ))}
            <span className="view-indicator" style={{
              width: `${100 / 4}%`,
              left: `${(vsActive * 100) / 4}%`,
            }} />
          </div>
          <CodeBlock code={`<div className="view-switcher">
  <button className="view-tab active">日</button>
  <button className="view-tab">周</button>
  <button className="view-tab">月</button>
  <span className="view-indicator" />
</div>`} />
          <PropTable rows={[
            { name: "view-switcher", type: "class", description: "分段选择器容器" },
            { name: "view-tab", type: "class", description: "切换标签页" },
            { name: "view-indicator", type: "class", description: "滑动指示器" },
          ]} />
        </div>

        {/* ===== Schedule Card ===== */}
        <div ref={(el) => { sectionRefs.current["schedule-card"] = el; }} id="schedule-card">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>日程卡片 Schedule Card</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            日程卡片使用 <code>.sched-card</code>，包含时间、标题、描述、标签、状态徽标。
          </p>
          <div className="sched-card" style={{ maxWidth: 420, marginLeft: 0, cursor: "default", position: "relative" }}>
            <div className="sched-card-time">09:00 — 10:30</div>
            <div className="sched-card-title">项目评审会议</div>
            <div className="sched-card-desc">与设计团队评审 Q2 里程碑交付物</div>
            <div className="sched-card-tags">
              <span className="sched-tag-chip" style={{ borderColor: "#6aa0d6", color: "#6aa0d6" }}>设计</span>
              <span className="sched-tag-chip" style={{ borderColor: "#7ab87a", color: "#7ab87a" }}>评审</span>
            </div>
            <span className="sched-status-badge status-in_progress">进行中</span>
          </div>
          <CodeBlock code={`<div className="sched-card">
  <div className="sched-card-time">09:00 — 10:30</div>
  <div className="sched-card-title">项目评审会议</div>
  <div className="sched-card-desc">描述文本</div>
  <div className="sched-card-tags">
    <span className="sched-tag-chip">设计</span>
  </div>
  <span className="sched-status-badge status-in_progress">进行中</span>
</div>`} />
          <PropTable rows={[
            { name: "sched-card", type: "class", description: "日程卡片容器" },
            { name: "sched-card-time", type: "class", description: "时间行" },
            { name: "sched-card-title", type: "class", description: "标题" },
            { name: "sched-card-desc", type: "class", description: "描述" },
            { name: "sched-card-tags", type: "class", description: "标签行" },
            { name: "sched-tag-chip", type: "class", description: "标签徽标" },
            { name: "sched-status-badge", type: "class", description: "状态徽标" },
          ]} />
        </div>

        {/* ===== Badges / Tags ===== */}
        <div ref={(el) => { sectionRefs.current.badges = el; }} id="badges">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>状态徽标 / 标签</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            状态徽标使用 <code>.sched-status-badge</code> + <code>.status-*</code>，标签使用 <code>.sched-tag-chip</code>。
          </p>
          <div style={{ display: "flex", flexWrap: "wrap", gap: 10, alignItems: "center" }}>
            <span className="sched-status-badge status-created">已创建</span>
            <span className="sched-status-badge status-in_progress">进行中</span>
            <span className="sched-status-badge status-completed">已完成</span>
            <span style={{ width: 1, height: 24, background: "var(--neu-border)", margin: "0 4px" }} />
            <span className="sched-tag-chip" style={{ borderColor: "#6aa0d6", color: "#6aa0d6" }}>蓝色标签</span>
            <span className="sched-tag-chip" style={{ borderColor: "#7ab87a", color: "#7ab87a" }}>绿色标签</span>
            <span className="sched-tag-chip" style={{ borderColor: "#e8a87c", color: "#e8a87c" }}>橙色标签</span>
          </div>
          <CodeBlock code={`<span className="sched-status-badge status-created">已创建</span>
<span className="sched-status-badge status-in_progress">进行中</span>
<span className="sched-status-badge status-completed">已完成</span>

<span className="sched-tag-chip" style={{ borderColor: "#6aa0d6", color: "#6aa0d6" }}>标签</span>`} />
          <PropTable rows={[
            { name: "status-created", type: "class", description: "灰色 — 已创建" },
            { name: "status-in_progress", type: "class", description: "蓝色 — 进行中" },
            { name: "status-completed", type: "class", description: "绿色 — 已完成" },
            { name: "sched-tag-chip", type: "class", description: "彩色标签" },
          ]} />
        </div>

        {/* ===== TreeView ===== */}
        <div ref={(el) => { sectionRefs.current["tree-view"] = el; }} id="tree-view">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>树形视图 TreeView</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            通用树形组件，支持单选 / 多选、自定义节点渲染、外部折叠控制。导入自 <code>@workspace/ui/components/tree-view</code>。
          </p>
          <div className="neu-card" style={{ padding: 16, maxWidth: 360 }}>
            <TreeView
              data={[
                { id: "1", label: "项目 A", children: [{ id: "1a", label: "子项 1" }, { id: "1b", label: "子项 2" }] },
                { id: "2", label: "项目 B", children: [{ id: "2a", label: "子项 3" }] },
                { id: "3", label: "项目 C" },
              ] as TreeNode[]}
            />
          </div>
          <CodeBlock code={`<TreeView
  data={[
    { id: "1", label: "项目 A", children: [...] },
    { id: "2", label: "项目 B" },
  ]}
/>`} />
          <PropTable rows={[
            { name: "data", type: "TreeNode[]", description: "树形数据" },
            { name: "selectedId", type: "string", description: "单选 — 当前选中 ID" },
            { name: "onSelect", type: "(id) => void", description: "单选回调" },
            { name: "selectedIds", type: "string[]", description: "多选 — 当前选中 ID 列表" },
            { name: "onSelectionChange", type: "(ids) => void", description: "多选回调" },
            { name: "renderNode", type: "(node, level, state) => ReactNode", description: "自定义节点渲染" },
            { name: "collapsedIds", type: "Set<string>", description: "外部折叠控制" },
            { name: "onToggle", type: "(id) => void", description: "折叠切换回调" },
            { name: "nodeClassName", type: "string", description: "节点类名" },
            { name: "branchClassName", type: "string", description: "子节点容器类名" },
          ]} />
        </div>

        {/* ===== ToolCardShell ===== */}
        <div ref={(el) => { sectionRefs.current["tool-card-shell"] = el; }} id="tool-card-shell">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>工具卡片 ToolCardShell</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            卡片包装组件，提供标题 + 内容区域。导入自 <code>@workspace/ui/components/tool-card-shell</code>。
          </p>
          <ToolCardShell title="示例工具">
            <p style={{ fontSize: 13, color: "var(--text-muted)", margin: 0 }}>这是卡片内容区域。</p>
          </ToolCardShell>
          <CodeBlock code={`<ToolCardShell title="示例工具">
  <p>卡片内容</p>
</ToolCardShell>`} />
          <PropTable rows={[
            { name: "title", type: "string", description: "卡片标题" },
            { name: "children", type: "ReactNode", description: "卡片内容" },
            { name: "className", type: "string", description: "额外 CSS 类名" },
          ]} />
        </div>

        {/* ===== BrowserTabs ===== */}
        <div ref={(el) => { sectionRefs.current["browser-tabs"] = el; }} id="browser-tabs">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>浏览器标签 BrowserTabs</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            浏览器风格标签页，支持图标 + 文字。导入自 <code>@workspace/ui/components/browser-tabs</code>。
          </p>
          <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
            <BrowserTabs
              tabs={[
                { id: "files", label: "文件", icon: FileText },
                { id: "settings", label: "设置", icon: Settings },
                { id: "profile", label: "个人", icon: User },
              ]}
              activeTab={browserTab}
              onTabChange={setBrowserTab}
            />
            <div className="neu-inset" style={{ padding: "16px 20px", fontSize: 13, color: "var(--text-muted)" }}>
              当前标签: {browserTab}
            </div>
          </div>
          <CodeBlock code={`<BrowserTabs
  tabs={[
    { id: "files", label: "文件", icon: FileIcon },
    { id: "settings", label: "设置", icon: SettingsIcon },
  ]}
  activeTab={activeTab}
  onTabChange={setActiveTab}
/>`} />
          <PropTable rows={[
            { name: "tabs", type: "{ id, label, icon }[]", description: "标签页配置" },
            { name: "activeTab", type: "string", description: "当前激活标签 ID" },
            { name: "onTabChange", type: "(tabId) => void", description: "切换回调" },
          ]} />
        </div>

        {/* ===== TransferSelectModal ===== */}
        <div ref={(el) => { sectionRefs.current["transfer-modal"] = el; }} id="transfer-modal">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>穿梭框 TransferSelectModal</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            穿梭选择弹窗，支持搜索。导入自 <code>@workspace/ui/components/transfer-select-modal</code>。
          </p>
          <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
            <button className="modal-btn modal-btn-primary" onClick={() => setTransferOpen(true)}>打开选择</button>
            <div style={{ fontSize: 13, color: "var(--text-muted)" }}>已选: {transferVals.join(", ") || "无"}</div>
            <TransferSelectModal
              open={transferOpen}
              onOpenChange={setTransferOpen}
              items={[
                { id: "1", name: "选项 A" },
                { id: "2", name: "选项 B" },
                { id: "3", name: "选项 C" },
              ]}
              selectedValues={transferVals}
              onChange={setTransferVals}
              title="选择项目"
            />
          </div>
          <CodeBlock code={`<TransferSelectModal
  open={open}
  onOpenChange={setOpen}
  items={[
    { id: "1", name: "选项 A" },
    { id: "2", name: "选项 B" },
  ]}
  selectedValues={selectedValues}
  onChange={setSelectedValues}
/>`} />
          <PropTable rows={[
            { name: "open", type: "boolean", description: "弹窗是否打开" },
            { name: "onOpenChange", type: "(open) => void", description: "打开/关闭回调" },
            { name: "items", type: "TransferItem[]", description: "候选项列表" },
            { name: "selectedValues", type: "string[]", description: "当前已选项" },
            { name: "onChange", type: "(values) => void", description: "选择变更回调" },
            { name: "title", type: "string", default: '"选择"', description: "弹窗标题" },
            { name: "placeholder", type: "string", default: '"搜索..."', description: "搜索框占位符" },
          ]} />
        </div>

        {/* ===== TagBadge ===== */}
        <div ref={(el) => { sectionRefs.current["tag-badge"] = el; }} id="tag-badge">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>标签徽标 TagBadge</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            色彩标签徽标，支持多种变体。导入自 <code>@workspace/ui/components/tag-badge</code>。
          </p>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
            <TagBadge name="默认" />
            <TagBadge name="蓝色" color="#6aa0d6" />
            <TagBadge name="绿色" color="#7ab87a" />
            <TagBadge name="outline" variant="outline" color="#c97a9a" />
            <TagBadge name="secondary" variant="secondary" color="#d69e6a" />
          </div>
          <CodeBlock code={`<TagBadge name="蓝色" color="#6aa0d6" />
<TagBadge name="outline" variant="outline" color="#c97a9a" />`} />
          <PropTable rows={[
            { name: "name", type: "string", description: "标签文本" },
            { name: "color", type: "string", description: "标签颜色" },
            { name: "variant", type: '"default" | "secondary" | "outline" | ...', default: '"default"', description: "Badge 变体" },
            { name: "className", type: "string", description: "额外 CSS 类名" },
          ]} />
        </div>

        {/* ===== ThemeToggle ===== */}
        <div ref={(el) => { sectionRefs.current["theme-toggle"] = el; }} id="theme-toggle">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>主题切换 ThemeToggle</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            三态主题切换按钮（亮色 / 暗色 / 系统）。导入自 <code>@workspace/ui/components/theme-toggle</code>。
          </p>
          <div className="neu-card" style={{ padding: 24, display: "flex", alignItems: "center", gap: 16 }}>
            <ThemeToggle />
            <span style={{ fontSize: 13, color: "var(--text-muted)" }}>点击切换亮色 / 暗色 / 系统</span>
          </div>
          <CodeBlock code={`<ThemeToggle
  className="theme-btn"
  iconClassName="theme-icon-wrap"
  onToggle={(nextTheme) => console.log(nextTheme)}
/>`} />
          <PropTable rows={[
            { name: "className", type: "string", description: "按钮 CSS 类名" },
            { name: "iconClassName", type: "string", description: "图标容器 CSS 类名" },
            { name: "onToggle", type: "(nextTheme) => void", description: "切换回调" },
          ]} />
        </div>

        {/* ===== ResizableSidebar ===== */}
        <div ref={(el) => { sectionRefs.current["resizable-sidebar"] = el; }} id="resizable-sidebar">
          <h2 style={{ fontSize: 15, fontWeight: 700, color: "var(--text)", marginBottom: 10 }}>可调侧栏 ResizableSidebar</h2>
          <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 14, lineHeight: 1.5 }}>
            可拖拽调整宽度的侧边栏容器，支持自管理（内置拖拽 + localStorage 持久化）和受控两种模式。导入自 <code>@workspace/ui/components/resizable-sidebar</code>。
          </p>
            <div style={{ display: "flex", gap: 0, minHeight: 120, borderRadius: "var(--neu-radius-sm)", overflow: "hidden", boxShadow: "var(--shadow-drop)" }}>
              <ResizableSidebar minWidth={200} maxWidth={400}>
                <div style={{ padding: "12px 16px", fontSize: 13, color: "var(--text)" }}>拖拽右侧边缘调整宽度（最小 200px）</div>
              </ResizableSidebar>
              <div style={{ flex: 1, padding: "12px 16px", fontSize: 13, color: "var(--text-muted)", background: "var(--bg)" }}>
                主内容区域（拖动分隔条到最左侧可折叠侧栏）
              </div>
            </div>
          <CodeBlock code={`{/* 自管理模式（推荐）—— 内置拖拽 + localStorage 持久化 */}
<ResizableSidebar minWidth={200} maxWidth={400}>
  <div>侧栏内容</div>
</ResizableSidebar>

{/* 受控模式 —— 由外部管理宽度和折叠状态 */}
<ResizableSidebar
  width={sidebarWidth}
  collapsed={collapsed}
  onWidthChange={(w, c) => { setSidebarWidth(w); setCollapsed(c); }}
>
  <div>侧栏内容</div>
</ResizableSidebar>`} />
          <PropTable rows={[
            { name: "children", type: "ReactNode", description: "侧边栏内容" },
            { name: "minWidth", type: "number", default: "300", description: "最小宽度（自管理模式）" },
            { name: "maxWidth", type: "number", default: "440", description: "最大宽度（自管理模式）" },
            { name: "collapseThreshold", type: "number", default: "minWidth * 0.5", description: "折叠阈值，拖拽到该值以下时隐藏侧栏" },
            { name: "width", type: "number", description: "受控模式：侧栏宽度" },
            { name: "collapsed", type: "boolean", description: "受控模式：是否折叠" },
            { name: "onWidthChange", type: "(width: number, collapsed: boolean) => void", description: "受控模式：拖拽回调" },
          ]} />
        </div>

      </div>
    </div>
  );
}
