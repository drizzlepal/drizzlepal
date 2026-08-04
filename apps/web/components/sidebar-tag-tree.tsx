"use client";

import { useState, useCallback, useEffect, useMemo } from "react";
import { TreeView, type TreeNode } from "@workspace/ui/components/tree-view";
import { MultiSelect } from "@workspace/ui/components/multi-select";
import {
  Dialog,
  DialogContent,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import {
  DropdownMenu,
  DropdownMenuTrigger,
  DropdownMenuContent,
  DropdownMenuItem,
} from "@workspace/ui/components/dropdown-menu";

interface TagTreeItem {
  id: string;
  name: string;
  color?: string;
  key?: string;
  children?: TagTreeItem[];
  relatedTagIds?: string[];
}

interface SidebarTagTreeProps {
  onTagSelect?: (tagId: string) => void;
  selectedTagId?: string;
  collapsed?: boolean;
}

const PRESET_COLORS = [
  "#6aa0d6", "#7ab87a", "#d69e6a", "#c97a9a",
  "#b87ac9", "#6ac9c9", "#d6c97a", "#e88a7a",
  "#7ac9a0", "#c97a7a", "#7a7ac9", "#c9c97a",
  "#a0d6a0", "#d6a0a0", "#a0a0d6", "#d6d6a0",
  "#7ac9b8", "#c97ab8", "#b8c97a", "#7ab8c9",
];

const MOCK_TAGS: TagTreeItem[] = [
  { id: "t1", name: "工作项目", children: [
    { id: "t1a", name: "产品设计", children: [
      { id: "t1a1", name: "用户研究", color: "#7ab87a" },
      { id: "t1a2", name: "线框图", color: "#7ab87a" },
      { id: "t1a3", name: "视觉设计", color: "#7ab87a" },
    ]},
    { id: "t1b", name: "开发任务", children: [
      { id: "t1b1", name: "前端实现", color: "#d69e6a" },
      { id: "t1b2", name: "API 集成", color: "#d69e6a" },
    ]},
    { id: "t1c", name: "项目管理", children: [
      { id: "t1c1", name: "迭代规划", color: "#6aa0d6" },
      { id: "t1c2", name: "进度跟踪", color: "#6aa0d6" },
    ]},
  ]},
  { id: "t2", name: "个人成长", children: [
    { id: "t2a", name: "阅读清单", color: "#c97a9a" },
    { id: "t2b", name: "技能学习", color: "#c97a9a" },
  ]},
  { id: "tt0", name: "工具标签", children: [
    { id: "tt1", name: "效率工具", children: [
      { id: "tt1a", name: "番茄钟", color: "#6aa0d6" },
      { id: "tt1b", name: "备忘录", color: "#6aa0d6" },
    ]},
    { id: "tt2", name: "分析工具", children: [
      { id: "tt2a", name: "工时统计", color: "#7ab87a" },
      { id: "tt2b", name: "数据看板", color: "#7ab87a" },
    ]},
  ]},
];

function findTag(id: string, list: TagTreeItem[]): TagTreeItem | null {
  for (const item of list) {
    if (item.id === id) return item;
    if (item.children) {
      const found = findTag(id, item.children);
      if (found) return found;
    }
  }
  return null;
}

function getTagPath(id: string, list: TagTreeItem[]): TagTreeItem[] {
  const path: TagTreeItem[] = [];
  function walk(items: TagTreeItem[]): boolean {
    for (const item of items) {
      if (item.id === id) { path.push(item); return true; }
      if (item.children && walk(item.children)) { path.push(item); return true; }
    }
    return false;
  }
  walk(list);
  return path.reverse();
}

function getTagColor(id: string, list: TagTreeItem[]): string {
  const path = getTagPath(id, list);
  for (const item of path) {
    if (item.color) return item.color;
  }
  return "#6aa0d6";
}

function removeTagFromList(id: string, list: TagTreeItem[]): boolean {
  for (let i = list.length - 1; i >= 0; i--) {
    const item = list[i]!;
    if (item.id === id) {
      list.splice(i, 1);
      return true;
    }
    if (item.children && removeTagFromList(id, item.children)) {
      if (item.children.length === 0) delete item.children;
      return true;
    }
  }
  return false;
}

function countDescendants(tag: TagTreeItem): number {
  let c = 0;
  if (tag.children) {
    for (const child of tag.children) {
      c += 1 + countDescendants(child);
    }
  }
  return c;
}

function getAllLeafTagOptions(tags: TagTreeItem[]): { label: string; value: string; color?: string }[] {
  const opts: { label: string; value: string; color?: string }[] = [];
  function walk(list: TagTreeItem[], prefix: string) {
    for (const item of list) {
      if (item.color) {
        opts.push({ label: prefix ? `${prefix} / ${item.name}` : item.name, value: item.id, color: item.color });
      }
      if (item.children) walk(item.children, prefix ? `${prefix} / ${item.name}` : item.name);
    }
  }
  walk(tags, "");
  return opts;
}

let _lastId = Date.now();

function genId(): string {
  return `tag-${++_lastId}`;
}

function getRandomColor(): string {
  return PRESET_COLORS[Math.floor(Math.random() * PRESET_COLORS.length)]!;
}

export function SidebarTagTree({ onTagSelect, selectedTagId, collapsed }: SidebarTagTreeProps) {
  const [tags, setTags] = useState<TagTreeItem[]>(() => {
    try {
      const saved = typeof window !== "undefined" && localStorage.getItem("_tagTree_mock");
      if (saved) return JSON.parse(saved) as TagTreeItem[];
    } catch { /* ignore */ }
    return MOCK_TAGS;
  });

  const [collapsedIds, setCollapsedIds] = useState<Set<string>>(new Set());

  // Modal state
  const [modal, setModal] = useState<{
    type: "add-category" | "edit-tag" | "add-subtag";
    tagId?: string;
    parentId?: string;
  } | null>(null);

  const [modalName, setModalName] = useState("");
  const [modalColor, setModalColor] = useState("");
  const [modalRelated, setModalRelated] = useState<string[]>([]);

  const [confirmDelete, setConfirmDelete] = useState<{ tag: TagTreeItem; count: number } | null>(null);

  // Save to localStorage on change
  useEffect(() => {
    try { localStorage.setItem("_tagTree_mock", JSON.stringify(tags)); } catch { /* ignore */ }
  }, [tags]);

  const saveTags = useCallback((newTags: TagTreeItem[]) => {
    setTags(newTags);
    try { localStorage.setItem("_tagTree_mock", JSON.stringify(newTags)); } catch { /* ignore */ }
  }, []);

  const toggleCollapse = useCallback((id: string) => {
    setCollapsedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }, []);

  const handleDotClick = useCallback((tagId: string) => {
    const tag = findTag(tagId, tags);
    if (!tag || (tag.children && tag.children.length > 0)) return;
    setModalColor(tag.color || "#6aa0d6");
    setModal({ type: "edit-tag", tagId });
  }, [tags]);

  const openAddCategory = useCallback(() => {
    setModalName("");
    setModal({ type: "add-category" });
  }, []);

  const openEditTag = useCallback((tagId: string) => {
    const tag = findTag(tagId, tags);
    if (!tag) return;
    setModalName(tag.name);
    setModalColor(tag.color || "");
    setModalRelated(tag.relatedTagIds || []);
    setModal({ type: "edit-tag", tagId });
  }, [tags]);

  const openAddSubtag = useCallback((parentId: string) => {
    const parent = findTag(parentId, tags);
    const parentColor = parent ? getTagColor(parentId, tags) : "";
    setModalName("");
    setModalColor(parentColor);
    setModalRelated([]);
    setModal({ type: "add-subtag", parentId });
  }, [tags]);

  const openDeleteConfirm = useCallback((tagId: string) => {
    const tag = findTag(tagId, tags);
    if (!tag) return;
    const count = 1 + countDescendants(tag);
    setConfirmDelete({ tag, count });
  }, [tags]);

  const handleSaveModal = useCallback(() => {
    if (!modal) return;
    const name = modalName.trim();
    if (!name) return;

    const newTags = structuredClone(tags);

    if (modal.type === "add-category") {
      const newTag: TagTreeItem = { id: genId(), name, children: [] };
      newTags.push(newTag);
      saveTags(newTags);
    } else if (modal.type === "edit-tag" && modal.tagId) {
      const tag = findTag(modal.tagId, newTags);
      if (tag) {
        tag.name = name;
        if (modalColor) tag.color = modalColor;
        else delete tag.color;
        if (modalRelated.length > 0) tag.relatedTagIds = modalRelated;
        else delete tag.relatedTagIds;
      }
      saveTags(newTags);
    } else if (modal.type === "add-subtag" && modal.parentId) {
      const parent = findTag(modal.parentId, newTags);
      if (parent) {
        if (!parent.children) parent.children = [];
        const newSub: TagTreeItem = { id: genId(), name };
        if (modalColor) newSub.color = modalColor;
        if (modalRelated.length > 0) newSub.relatedTagIds = modalRelated;
        parent.children.push(newSub);
      }
      saveTags(newTags);
    }

    setModal(null);
  }, [modal, modalName, modalColor, modalRelated, tags, saveTags]);

  const handleConfirmDelete = useCallback(() => {
    if (!confirmDelete) return;
    const newTags = structuredClone(tags);
    removeTagFromList(confirmDelete.tag.id, newTags);
    saveTags(newTags);
    setConfirmDelete(null);
  }, [confirmDelete, tags, saveTags]);

  const leafOptions = useMemo(() => getAllLeafTagOptions(tags), [tags]);

  return (
    <>
      <div id="tagSection">
        <div className="section-header">
          <span className="section-title">🏷️ 标签</span>
          <button className="section-action" onClick={openAddCategory}>+ 新建</button>
        </div>
        <div className="tag-tree">
          <TreeView
            data={tags as TreeNode[]}
            selectedId={selectedTagId}
            onSelect={onTagSelect}
            collapsedIds={collapsedIds}
            onToggle={toggleCollapse}
            nodeClassName="tag-item"
            branchClassName="tag-sub"
            renderNode={(node, level, { collapsed: isTreeCollapsed, selected }) => {
              const item = node as unknown as TagTreeItem;
              const hasKids = item.children && item.children.length > 0;
              const lvlClass = "level-" + Math.min(level + 1, 3);
              const dotColor = item.color || (hasKids ? undefined : getTagColor(item.id, tags));

              return (
                <div
                  className={`tag-item ${lvlClass}${selected ? " pm-cat-sel" : ""}`}
                  onClick={() => {
                    if (hasKids) toggleCollapse(item.id);
                    onTagSelect?.(item.id);
                  }}
                  data-tag-id={item.id}
                >
                  {hasKids ? (
                    <span
                      className={`chevron${isTreeCollapsed ? "" : " open"}`}
                      onClick={(e) => { e.stopPropagation(); toggleCollapse(item.id); }}
                    >
                      ▶
                    </span>
                  ) : (
                    <span className="chevron chevron-invisible">▶</span>
                  )}
                  {!hasKids && dotColor && (
                    <span
                      className="tag-dot"
                      style={{ background: dotColor }}
                      onClick={(e) => { e.stopPropagation(); handleDotClick(item.id); }}
                      title="点击更换颜色"
                    />
                  )}
                  {collapsed ? null : (
                    <span className="tag-name-span" id={`tagName-${item.id}`}>{item.name}</span>
                  )}
                  {item.key && !collapsed && (
                    <code className="tag-key-label">{item.key}</code>
                  )}
                  {item.relatedTagIds && item.relatedTagIds.length > 0 && !collapsed && (
                    <span className="tag-related-badges">
                      {item.relatedTagIds.map((rid) => {
                        const rt = findTag(rid, tags);
                        if (!rt) return null;
                        const rc = rt.color || "#6aa0d6";
                        return (
                          <span
                            key={rid}
                            className="tag-related-pill"
                            style={{
                              background: `${rc}22`,
                              color: rc,
                              border: `1px solid ${rc}44`,
                            }}
                          >
                            {rt.name}
                          </span>
                        );
                      })}
                    </span>
                  )}
                  {dotColor && !collapsed && (
                    <span className="tag-glow" style={{ background: dotColor }} />
                  )}
                  <span className="tag-actions" onClick={(e) => e.stopPropagation()}>
                    <DropdownMenu>
                      <DropdownMenuTrigger asChild>
                        <span className="tag-more-btn">
                          ⋮
                        </span>
                      </DropdownMenuTrigger>
                      <DropdownMenuContent align="end" className="neu-dropdown">
                        <DropdownMenuItem onClick={() => openEditTag(item.id)}>✎ 编辑</DropdownMenuItem>
                        {hasKids && <DropdownMenuItem onClick={() => openAddSubtag(item.id)}>+ 新增</DropdownMenuItem>}
                        <DropdownMenuItem onClick={() => openDeleteConfirm(item.id)}>✕ 删除</DropdownMenuItem>
                      </DropdownMenuContent>
                    </DropdownMenu>
                  </span>
                </div>
              );
            }}
          />
        </div>
      </div>

      {/* Add/Edit/Subtag Dialog */}
      <Dialog open={modal !== null} onOpenChange={(open) => { if (!open) setModal(null); }}>
        <DialogContent className="neu-card" style={{ maxWidth: "480px" }}>
          <DialogTitle>
            {modal?.type === "add-category" && "新建标签类别"}
            {modal?.type === "edit-tag" && `编辑标签 — ${(modal?.tagId && findTag(modal.tagId, tags)?.name) || ""}`}
            {modal?.type === "add-subtag" && `添加子标签 — ${(modal?.parentId && findTag(modal.parentId, tags)?.name) || ""}`}
          </DialogTitle>
          <div style={{ display: "flex", flexDirection: "column", gap: "16px" }}>
            <div className="modal-field">
              <label className="modal-label">标签名称</label>
              <input
                className="modal-input"
                value={modalName}
                onChange={(e) => setModalName(e.target.value)}
                onKeyDown={(e) => { if (e.key === "Enter") handleSaveModal(); }}
                autoFocus
                placeholder={
                  modal?.type === "add-category" ? "例如：市场运营" :
                  modal?.type === "add-subtag" ? "例如：社交媒体" : ""
                }
              />
            </div>

            {(modal?.type === "edit-tag" || modal?.type === "add-subtag") && (
              <div className="modal-field">
                <label className="modal-label">标签颜色</label>
                <div style={{ display: "flex", gap: "6px", flexWrap: "wrap", marginTop: "6px" }}>
                  {PRESET_COLORS.map((c) => (
                    <span
                      key={c}
                      onClick={() => setModalColor(c)}
                      style={{
                        width: "28px", height: "28px", borderRadius: "50%", background: c,
                        cursor: "pointer", border: modalColor === c ? "2px solid var(--text)" : "2px solid transparent",
                        transition: "border 0.15s",
                      }}
                    />
                  ))}
                </div>
                <div style={{ display: "flex", alignItems: "center", gap: "8px", marginTop: "8px" }}>
                  <span
                    className="tag-related-pill"
                    style={{ background: `${modalColor || "#6aa0d6"}22`, color: modalColor || "#6aa0d6", border: `1px solid ${modalColor || "#6aa0d6"}44`, fontSize: "13px", padding: "4px 12px" }}
                  >
                    预览标签
                  </span>
                  <button
                    className="modal-btn modal-btn-secondary"
                    onClick={() => setModalColor(getRandomColor())}
                    style={{ padding: "4px 12px", fontSize: "12px" }}
                  >
                    随机
                  </button>
                </div>
              </div>
            )}

            {(modal?.type === "edit-tag" || modal?.type === "add-subtag") && leafOptions.length > 0 && (
              <div className="modal-field">
                <label className="modal-label">关联标签</label>
                <MultiSelect
                  value={modalRelated}
                  onValueChange={setModalRelated}
                  options={leafOptions}
                  placeholder="搜索并选择关联标签…"
                />
              </div>
            )}
          </div>
          <div className="modal-actions" style={{ marginTop: "8px" }}>
            <button className="modal-btn modal-btn-secondary" onClick={() => setModal(null)}>取消</button>
            <button className="modal-btn modal-btn-primary" onClick={handleSaveModal}>
              {modal?.type === "edit-tag" ? "保存" : "创建"}
            </button>
          </div>
        </DialogContent>
      </Dialog>

      {/* Confirm delete dialog */}
      <Dialog open={confirmDelete !== null} onOpenChange={(open) => { if (!open) setConfirmDelete(null); }}>
        <DialogContent className="neu-card" style={{ maxWidth: "420px" }}>
          <DialogTitle>删除标签</DialogTitle>
          <p style={{ fontSize: "14px", color: "var(--text)", lineHeight: "1.6" }}>
            确定删除「{confirmDelete?.tag.name}」及其 {confirmDelete ? confirmDelete.count - 1 : 0} 个子标签？相关的日程不会删除。
          </p>
          <div className="modal-actions">
            <button className="modal-btn modal-btn-secondary" onClick={() => setConfirmDelete(null)}>取消</button>
            <button className="modal-btn modal-btn-danger" onClick={handleConfirmDelete}>删除</button>
          </div>
        </DialogContent>
      </Dialog>
    </>
  );
}

