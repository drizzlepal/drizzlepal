"use client";

import { useState, useEffect, useRef, useCallback, useMemo } from "react";
import { useSidebarContent } from "@/app/(dashboard)/layout";
import { SidebarTagTree } from "@/components/sidebar-tag-tree";
import { ScheduleForm } from "@/app/(dashboard)/schedules/components/schedule-form";
import { fetchSchedules, createSchedule, updateSchedule, deleteSchedule, fetchScheduleDetails, createScheduleDetail, updateScheduleDetail, deleteScheduleDetail } from "@/lib/schedule-api";
import { fetchTagCategories, fetchTags } from "@/lib/tag-api";
import type { Schedule, ScheduleFilter, ScheduleDetail } from "@/lib/schedule-api";
import type { Tag, TagCategory } from "@/lib/models";
import { toast } from "@workspace/ui/lib/sonner";

type ViewType = "day" | "week" | "month" | "timeline";

interface ViewCard {
  id: string;
  scheduleId: string;
  title: string;
  desc: string;
  time: string;
  endTime: string;
  tagIds: string[];
  tagColors: string[];
  tagNames: string[];
  day: number;
  statusTagId?: string;
  statusLabel: string;
  detailCount: number;
}

function pad2(n: number): string {
  return String(n).padStart(2, "0");
}

function getTodayDate(): number {
  return new Date().getDate();
}

function getMondayDate(): number {
  const d = new Date();
  const day = d.getDay();
  const diff = d.getDate() - day + (day === 0 ? -6 : 1);
  return diff;
}

function formatDateByDay(day: number): string {
  const now = new Date();
  const d = new Date(now.getFullYear(), now.getMonth(), day);
  const labels = ["日", "一", "二", "三", "四", "五", "六"];
  return `${d.getMonth() + 1}/${pad2(d.getDate())} 周${labels[d.getDay()]}`;
}

function formatDispEndTime(endTime: string): string {
  if (!endTime) return "";
  return endTime;
}

function escHtml(s: string): string {
  return s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
}

function timeToMinutes(t: string): number {
  const [h, m] = t.split(":").map(Number);
  return (h ?? 0) * 60 + (m ?? 0);
}

function formatTime(d: Date): string {
  return `${pad2(d.getHours())}:${pad2(d.getMinutes())}`;
}

function getDayOfMonth(d: Date): number {
  return d.getDate();
}

function statusLabel(statusTagId?: string, tagMap?: Map<string, Tag>): string {
  if (!statusTagId || !tagMap) return "已创建";
  const tag = tagMap.get(statusTagId);
  return tag?.name ?? "已创建";
}

const STATUS_CLASSES: Record<string, string> = {
  created: "status-created",
  in_progress: "status-in_progress",
  completed: "status-completed",
  archived: "status-archived",
};

export default function SchedulesPage() {
  const { setSidebarContent } = useSidebarContent();

  useEffect(() => {
    setSidebarContent(<SidebarTagTree />);
    return () => setSidebarContent(null);
  }, [setSidebarContent]);

  const today = getTodayDate();
  const mon = getMondayDate();

  const [viewCards, setViewCards] = useState<ViewCard[]>([]);
  const [view, setView] = useState<ViewType>("week");
  const [selDay, setSelDay] = useState(today);
  const [filterKw, setFilterKw] = useState("");
  const [showArchived, setShowArchived] = useState(false);
  const [drawerCard, setDrawerCard] = useState<ViewCard | null>(null);
  const [drawerDetails, setDrawerDetails] = useState<ScheduleDetail[]>([]);
  const [drawerDetailInput, setDrawerDetailInput] = useState("");
  const [monthDrawerDay, setMonthDrawerDay] = useState<number | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [editingSchedule, setEditingSchedule] = useState<Schedule | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [tags, setTags] = useState<Tag[]>([]);
  const [categories, setCategories] = useState<TagCategory[]>([]);
  const tagMap = useMemo(() => new Map(tags.map((t) => [t.id, t])), [tags]);
  const categoryMap = useMemo(() => new Map(categories.map((c) => [c.id, c])), [categories]);

  const getTagColor = useCallback((tagId: string): string => {
    const tag = tagMap.get(tagId);
    if (tag) return tag.color;
    const cat = categoryMap.get(tagId);
    return cat?.color ?? "var(--text-muted)";
  }, [tagMap, categoryMap]);

  const getTagName = useCallback((tagId: string): string => {
    const tag = tagMap.get(tagId);
    if (tag) return tag.name;
    const cat = categoryMap.get(tagId);
    return cat?.name ?? tagId;
  }, [tagMap, categoryMap]);

  const loadData = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const [scheduleRes, tagData, catData] = await Promise.all([
        fetchSchedules({ page: 1, pageSize: 100 }),
        fetchTags({ pageSize: 500 }),
        fetchTagCategories({ pageSize: 100 }),
      ]);

      const fetchedTags = (tagData.data ?? []).filter(
        (item): item is Tag => "categoryId" in item,
      );
      const fetchedCategories = (catData.data ?? []).filter(
        (item): item is TagCategory => !("categoryId" in item),
      );

      const localTagMap = new Map(fetchedTags.map((t) => [t.id, t]));
      const localCategoryMap = new Map(fetchedCategories.map((c) => [c.id, c]));

      const toViewCardWithMaps = (s: Schedule): ViewCard => {
        const st = new Date(s.startTime);
        const et = new Date(s.endTime);
        const resolvedTagIds = s.tagIds ?? [];
        return {
          id: s.id,
          scheduleId: s.id,
          title: s.title,
          desc: s.description,
          time: formatTime(st),
          endTime: formatTime(et),
          tagIds: resolvedTagIds,
          tagColors: resolvedTagIds.map((id) => {
            const tag = localTagMap.get(id);
            if (tag) return tag.color;
            return localCategoryMap.get(id)?.color ?? "var(--text-muted)";
          }),
          tagNames: resolvedTagIds.map((id) => {
            const tag = localTagMap.get(id);
            if (tag) return tag.name;
            return localCategoryMap.get(id)?.name ?? id;
          }),
          day: getDayOfMonth(st),
          statusTagId: s.statusTagId,
          statusLabel: localTagMap.get(s.statusTagId ?? "")?.name ?? "已创建",
          detailCount: s.detailCount ?? 0,
        };
      };

      setTags(fetchedTags);
      setCategories(fetchedCategories);
      setViewCards((scheduleRes.data ?? []).map((s) => toViewCardWithMaps(s)));
    } catch (err) {
      console.error("Failed to load schedules:", err);
      setError("加载日程失败，请检查后端服务是否运行");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  function toViewCard(s: Schedule): ViewCard {
    const st = new Date(s.startTime);
    const et = new Date(s.endTime);
    return {
      id: s.id,
      scheduleId: s.id,
      title: s.title,
      desc: s.description,
      time: formatTime(st),
      endTime: formatTime(et),
      tagIds: s.tagIds ?? [],
      tagColors: (s.tagIds ?? []).map((id) => getTagColor(id)),
      tagNames: (s.tagIds ?? []).map((id) => getTagName(id)),
      day: getDayOfMonth(st),
      statusTagId: s.statusTagId,
      statusLabel: statusLabel(s.statusTagId, tagMap),
      detailCount: s.detailCount ?? 0,
    };
  }

  function toScheduleInput(vc: ViewCard): Omit<Schedule, "id" | "createdAt" | "updatedAt"> {
    const now = new Date();
    const st = new Date(now.getFullYear(), now.getMonth(), vc.day, ...vc.time.split(":").map(Number));
    const et = new Date(now.getFullYear(), now.getMonth(), vc.day, ...vc.endTime.split(":").map(Number));
    return {
      title: vc.title,
      description: vc.desc,
      startTime: st,
      endTime: et,
      location: "",
      statusTagId: vc.statusTagId,
      priorityTagId: undefined,
      tagIds: vc.tagIds,
    };
  }

  const refreshCards = useCallback(async () => {
    try {
      const res = await fetchSchedules({ page: 1, pageSize: 100 });
      setViewCards((res.data ?? []).map((s) => toViewCard(s)));
    } catch {
      // silent
    }
  }, [tagMap, categoryMap]);

  const handleFormSubmit = async (data: Omit<Schedule, "id" | "createdAt" | "updatedAt">) => {
    try {
      if (editingSchedule) {
        await updateSchedule(editingSchedule.id, data);
        toast.success("日程已更新");
      } else {
        await createSchedule(data);
        toast.success("日程已创建");
      }
      setFormOpen(false);
      setEditingSchedule(null);
      await loadData();
    } catch {
      toast.error("操作失败");
    }
  };

  const openCreateForm = () => {
    setEditingSchedule(null);
    setFormOpen(true);
  };

  const openEditForm = (card: ViewCard) => {
    const schedule: Schedule = {
      id: card.scheduleId,
      title: card.title,
      description: card.desc,
      startTime: new Date(),
      endTime: new Date(),
      location: "",
      statusTagId: card.statusTagId,
      tagIds: card.tagIds,
      createdAt: new Date(),
      updatedAt: new Date(),
    };
    setEditingSchedule(schedule);
    setFormOpen(true);
  };

  const handleAdvanceStatus = async (id: string) => {
    try {
      const card = viewCards.find((c) => c.id === id);
      if (!card || card.statusLabel === "archived") return;
      await updateSchedule(id, { statusTagId: "completed" });
      await refreshCards();
      toast.success("状态已更新");
    } catch {
      toast.error("状态更新失败");
    }
  };

  const handleArchive = async (id: string) => {
    try {
      await updateSchedule(id, { statusTagId: "archived" });
      await refreshCards();
      toast.success("已归档");
    } catch {
      toast.error("归档失败");
    }
  };

  const handleUnarchive = async (id: string) => {
    try {
      await updateSchedule(id, { statusTagId: "created" });
      await refreshCards();
      toast.success("已取消归档");
    } catch {
      toast.error("取消归档失败");
    }
  };

  const handleDeleteCard = async (id: string) => {
    try {
      await deleteSchedule(id);
      await refreshCards();
      toast.success("已删除");
    } catch {
      toast.error("删除失败");
    }
  };

  const openDetailsDrawer = async (card: ViewCard) => {
    setDrawerCard(card);
    try {
      const details = await fetchScheduleDetails(card.scheduleId);
      setDrawerDetails(details);
    } catch {
      setDrawerDetails([]);
    }
  };

  const addDetail = async () => {
    if (!drawerCard || !drawerDetailInput.trim()) return;
    try {
      await createScheduleDetail(drawerCard.scheduleId, { title: drawerDetailInput.trim(), description: undefined, statusTagId: "created" });
      setDrawerDetailInput("");
      const details = await fetchScheduleDetails(drawerCard.scheduleId);
      setDrawerDetails(details);
      toast.success("明细已添加");
    } catch {
      toast.error("添加明细失败");
    }
  };

  const toggleDetailStatus = async (detailIdx: number) => {
    if (!drawerCard) return;
    const detail = drawerDetails[detailIdx];
    if (!detail) return;
    const nextStatus = detail.statusTagId === "completed" ? "created" : "completed";
    try {
      await updateScheduleDetail(drawerCard.scheduleId, detail.id, { statusTagId: nextStatus });
      const details = await fetchScheduleDetails(drawerCard.scheduleId);
      setDrawerDetails(details);
    } catch {
      toast.error("状态更新失败");
    }
  };

  const openMonthDayDrawer = (day: number) => {
    setMonthDrawerDay(day);
  };

  const visibleCards = useMemo(
    () => viewCards.filter((c) => {
      if (!showArchived && c.statusLabel === "archived") return false;
      if (filterKw) {
        const kw = filterKw.toLowerCase();
        if (!c.title.toLowerCase().includes(kw) && !c.desc.toLowerCase().includes(kw)) return false;
      }
      return true;
    }),
    [viewCards, showArchived, filterKw],
  );

  const dayCards = useMemo(
    () => visibleCards.filter((c) => c.day === selDay),
    [visibleCards, selDay],
  );

  const weekDayCards = useCallback(
    (day: number) => visibleCards.filter((c) => c.day === day),
    [visibleCards],
  );

  if (loading && viewCards.length === 0) {
    return (
      <div className="view-toolbar-wrap">
        <div className="view-switcher" />
        <div className="view-container" style={{ display: "flex", justifyContent: "center", padding: 40 }}>
          <span>加载中...</span>
        </div>
      </div>
    );
  }

  if (error && viewCards.length === 0) {
    return (
      <div className="view-toolbar-wrap">
        <div className="view-switcher" />
        <div className="view-container" style={{ display: "flex", flexDirection: "column", justifyContent: "center", alignItems: "center", padding: 40, gap: 16 }}>
          <span style={{ color: "var(--text-muted)" }}>{error}</span>
          <button className="toolbar-btn toolbar-btn-primary" onClick={loadData}>重试</button>
        </div>
      </div>
    );
  }

  return (
    <>
      <div className="view-toolbar-wrap">
        <ViewSwitcher view={view} onChange={setView} />
        <ViewToolbar
          filterKw={filterKw}
          onFilterChange={setFilterKw}
          showArchived={showArchived}
          onToggleArchived={() => setShowArchived((v) => !v)}
          onToday={() => setSelDay(today)}
          onRefresh={loadData}
          onCreateNew={openCreateForm}
          loading={loading}
        />
      </div>
      <div className="view-container">
        {view === "day" && (
          <DayView
            selDay={selDay}
            cards={dayCards}
            tagMap={tagMap}
            onAdvance={handleAdvanceStatus}
            onArchive={handleArchive}
            onUnarchive={handleUnarchive}
            onEdit={openEditForm}
            onDelete={handleDeleteCard}
            onOpenDetails={openDetailsDrawer}
          />
        )}
        {view === "week" && (
          <WeekView
            selDay={selDay}
            onSelectDay={setSelDay}
            cards={visibleCards}
            weekDayCards={weekDayCards}
            tagMap={tagMap}
            onAdvance={handleAdvanceStatus}
            onArchive={handleArchive}
            onUnarchive={handleUnarchive}
            onEdit={openEditForm}
            onDelete={handleDeleteCard}
            onOpenDetails={openDetailsDrawer}
          />
        )}
        {view === "month" && (
          <MonthView
            cards={visibleCards}
            tagMap={tagMap}
            onOpenDay={openMonthDayDrawer}
            onEdit={openEditForm}
          />
        )}
        {view === "timeline" && (
          <TimelineView
            cards={visibleCards}
            tagMap={tagMap}
            filterKw={filterKw}
            onFilterChange={setFilterKw}
            showArchived={showArchived}
            onAdvance={handleAdvanceStatus}
            onArchive={handleArchive}
            onUnarchive={handleUnarchive}
            onEdit={openEditForm}
            onDelete={handleDeleteCard}
            onOpenDetails={openDetailsDrawer}
          />
        )}
      </div>

      <ScheduleForm
        open={formOpen}
        onOpenChange={(open) => {
          setFormOpen(open);
          if (!open) setEditingSchedule(null);
        }}
        onSubmit={handleFormSubmit}
        schedule={editingSchedule}
      />

      {drawerCard && (
        <DetailsDrawer
          card={drawerCard}
          details={drawerDetails}
          detailInput={drawerDetailInput}
          onDetailInputChange={setDrawerDetailInput}
          onAddDetail={addDetail}
          onClose={() => { setDrawerCard(null); setDrawerDetails([]); }}
          onToggleDetail={toggleDetailStatus}
        />
      )}

      {monthDrawerDay !== null && (
        <DayDrawer
          day={monthDrawerDay}
          cards={visibleCards.filter((c) => c.day === monthDrawerDay)}
          tagMap={tagMap}
          onClose={() => setMonthDrawerDay(null)}
          onAdvance={handleAdvanceStatus}
          onArchive={handleArchive}
          onEdit={openEditForm}
          onDelete={handleDeleteCard}
          onOpenDetails={openDetailsDrawer}
        />
      )}
    </>
  );
}

function ViewSwitcher({ view, onChange }: { view: ViewType; onChange: (v: ViewType) => void }) {
  const tabs: { id: ViewType; label: string }[] = [
    { id: "day", label: "日" },
    { id: "week", label: "周" },
    { id: "month", label: "月" },
    { id: "timeline", label: "时间线" },
  ];

  const indicatorRef = useRef<HTMLDivElement>(null);
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const container = containerRef.current;
    const indicator = indicatorRef.current;
    if (!container || !indicator) return;
    const active = container.querySelector(".view-tab.active") as HTMLElement;
    if (active) {
      const cr = container.getBoundingClientRect();
      const ar = active.getBoundingClientRect();
      indicator.style.left = ar.left - cr.left + "px";
      indicator.style.width = ar.width + "px";
    }
  }, [view]);

  return (
    <div className="view-switcher" ref={containerRef}>
      <div className="view-indicator" ref={indicatorRef} />
      {tabs.map((t) => (
        <button
          key={t.id}
          className={`view-tab${view === t.id ? " active" : ""}`}
          onClick={() => onChange(t.id)}
        >
          {t.label}
        </button>
      ))}
    </div>
  );
}

function ViewToolbar({
  filterKw, onFilterChange, showArchived, onToggleArchived,
  onToday, onRefresh, onCreateNew, loading,
}: {
  filterKw: string; onFilterChange: (v: string) => void;
  showArchived: boolean; onToggleArchived: () => void;
  onToday: () => void; onRefresh: () => void; onCreateNew: () => void;
  loading?: boolean;
}) {
  return (
    <div className="view-toolbar">
      <button className="toolbar-btn toolbar-btn-today" onClick={onToday} title="回到今天">
        <svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><line x1="12" y1="12" x2="16" y2="8"/></svg>
        今天
      </button>
      <div className="toolbar-divider" />
      <div className="toolbar-search">
        <svg viewBox="0 0 24 24"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input type="text" placeholder="关键字筛选…" value={filterKw} onChange={(e) => onFilterChange(e.target.value)} />
      </div>
      <button className="toolbar-btn" onClick={onToggleArchived} title="显示/隐藏归档">
        <svg viewBox="0 0 24 24"><polyline points="21 8 21 21 3 21 3 8"/><rect x="1" y="3" width="22" height="5"/><line x1="10" y1="12" x2="14" y2="12"/></svg>
      </button>
      <div className="toolbar-divider" />
      <button className={`toolbar-btn${loading ? " toolbar-btn-loading" : ""}`} onClick={onRefresh} title="刷新数据">
        <svg viewBox="0 0 24 24"><polyline points="23 4 23 10 17 10"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/></svg>
      </button>
      <div className="toolbar-divider" />
      <button className="toolbar-btn toolbar-btn-primary" onClick={onCreateNew}>
        <svg viewBox="0 0 24 24"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
        新建
      </button>
    </div>
  );
}

function ScheduleCardView({
  card, tagMap, showGrabHandle = true, onAdvance, onArchive, onUnarchive,
  onEdit, onDelete, onOpenDetails,
}: {
  card: ViewCard; tagMap: Map<string, Tag>;
  showGrabHandle?: boolean;
  onAdvance: (id: string) => void; onArchive: (id: string) => void;
  onUnarchive: (id: string) => void; onEdit: (card: ViewCard) => void;
  onDelete: (id: string) => void; onOpenDetails: (card: ViewCard) => void;
}) {
  const isArchived = card.statusLabel === "archived";
  const color = card.tagIds.length > 0 ? (card.tagColors[0] ?? "var(--text-muted)") : "var(--text-muted)";

  return (
    <div className={`sched-card${isArchived ? " archived-card" : ""}`} data-id={card.id} data-time={card.time}>
      {showGrabHandle && (
        <div className="grab-handle">
          <span /><span /><span /><span /><span /><span />
        </div>
      )}
      <div className="sched-card-actions">
        {isArchived ? (
          <button className="sched-action-btn" onClick={(e) => { e.stopPropagation(); onUnarchive(card.id); }} title="取消归档">↩️</button>
        ) : (
          <>
            <button className="sched-action-btn" onClick={(e) => { e.stopPropagation(); onEdit(card); }} title="编辑">✎</button>
            {card.statusLabel !== "archived" && (
              <button className="sched-action-btn" onClick={(e) => { e.stopPropagation(); onAdvance(card.id); }} title="推进">▶</button>
            )}
            <button className="sched-action-btn" onClick={(e) => { e.stopPropagation(); onArchive(card.id); }} title="归档">📦</button>
          </>
        )}
      </div>
      <div className="sched-card-time">
        {formatDateByDay(card.day)} {card.time}
        {card.endTime && (card.statusLabel === "completed" || card.statusLabel === "archived") && (
          <> – {formatDispEndTime(card.endTime)}</>
        )}
        <span className={`sched-status-badge ${STATUS_CLASSES[card.statusLabel] ?? ""}`}>
          {card.statusLabel}
        </span>
      </div>
      <div className="sched-card-title">{escHtml(card.title)}</div>
      <div className="sched-card-desc">{escHtml(card.desc)}</div>
      {card.tagIds.length > 0 && (
        <div className="sched-card-tags">
          {card.tagIds.map((tid, i) => {
            const tc = card.tagColors[i] ?? "var(--text-muted)";
            const tn = card.tagNames[i] ?? tid;
            return (
              <span
                key={tid}
                className="sched-tag-chip"
                style={{ background: `${tc}20`, color: tc, borderColor: `${tc}40` }}
              >
                {tn}
              </span>
            );
          })}
        </div>
      )}
      <button className="sched-detail-count" onClick={(e) => { e.stopPropagation(); onOpenDetails(card); }}>
        {card.detailCount} 项明细
      </button>
    </div>
  );
}

function DayView({
  selDay, cards, tagMap, onAdvance, onArchive, onUnarchive, onEdit, onDelete, onOpenDetails,
}: {
  selDay: number; cards: ViewCard[]; tagMap: Map<string, Tag>;
  onAdvance: (id: string) => void; onArchive: (id: string) => void; onUnarchive: (id: string) => void;
  onEdit: (card: ViewCard) => void; onDelete: (id: string) => void; onOpenDetails: (card: ViewCard) => void;
}) {
  const now = new Date();
  const currentHour = now.getHours();
  const labels = ["日", "一", "二", "三", "四", "五", "六"];
  const dayOfWeek = labels[now.getDay()];

  return (
    <div className="day-view">
      <div className="day-header">
        <span className="day-header-date">{selDay}日 周{dayOfWeek}</span>
        <span className="day-header-count">{cards.length} 项日程</span>
      </div>
      {Array.from({ length: 24 }, (_, h) => {
        const hr = pad2(h) + ":00";
        const isNow = h === currentHour;
        const hrCards = cards.filter((c) => timeToMinutes(c.time) >= h * 60 && timeToMinutes(c.time) < (h + 1) * 60);
        return (
          <div key={h} className={`day-hour-row${isNow ? " now-row" : ""}`} data-time={hr}>
            <div className="day-hour-label">{hr}</div>
            <div className="day-hour-content">
              {isNow && (
                <div className="now-indicator">
                  <span className="now-dot" /><span className="now-line" />
                </div>
              )}
              {hrCards.map((c) => (
                <ScheduleCardView key={c.id} card={c} tagMap={tagMap} {...{ onAdvance, onArchive, onUnarchive, onEdit, onDelete, onOpenDetails }} />
              ))}
            </div>
          </div>
        );
      })}
    </div>
  );
}

function WeekView({
  selDay, onSelectDay, cards, weekDayCards, tagMap,
  onAdvance, onArchive, onUnarchive, onEdit, onDelete, onOpenDetails,
}: {
  selDay: number; onSelectDay: (d: number) => void; cards: ViewCard[];
  weekDayCards: (day: number) => ViewCard[]; tagMap: Map<string, Tag>;
  onAdvance: (id: string) => void; onArchive: (id: string) => void; onUnarchive: (id: string) => void;
  onEdit: (card: ViewCard) => void; onDelete: (id: string) => void; onOpenDetails: (card: ViewCard) => void;
}) {
  const today = getTodayDate();
  const mon = getMondayDate();
  const days = Array.from({ length: 7 }, (_, i) => mon + i);
  const dayNames = ["一", "二", "三", "四", "五", "六", "日"];
  const nowHr = new Date().getHours();
  const [animOutId, setAnimOutId] = useState<string | null>(null);

  const handleWeekDateClick = (day: number) => {
    if (day !== selDay) {
      setAnimOutId(selDay.toString());
      setTimeout(() => setAnimOutId(null), 380);
      onSelectDay(day);
    }
  };

  return (
    <>
      <div className="week-header">
        {days.map((dt, i) => {
          const isToday = dt === today;
          const isSelected = dt === selDay;
          const hasEvent = isSelected && weekDayCards(dt).length > 0;
          const isAnimOut = animOutId === dt.toString();
          return (
            <div key={dt}>
              <div className="week-day">{dayNames[i]}</div>
              <div
                className={`week-date${isToday ? " today" : ""}${isSelected ? " active" : ""}${hasEvent ? " has-event" : ""}${isAnimOut ? " popping-out" : ""}`}
                data-day={dt}
                onClick={() => handleWeekDateClick(dt)}
              >
                {dt}
              </div>
            </div>
          );
        })}
      </div>
      <div className="schedule-grid">
        {Array.from({ length: 24 }, (_, t) => {
          const tm = pad2(t) + ":00";
          const isNow = t === nowHr;
          const timeCards = cards.filter((c) => parseInt(c.time) === t && c.day === selDay);
          return (
            <div key={t} className={`time-slot${isNow ? " now-slot" : ""}`} data-time={tm}>
              <span className="time-label">{tm}</span>
              {isNow && <div className="slot-now-indicator" />}
              {timeCards.map((c) => (
                <ScheduleCardView key={c.id} card={c} tagMap={tagMap} {...{ onAdvance, onArchive, onUnarchive, onEdit, onDelete, onOpenDetails }} />
              ))}
            </div>
          );
        })}
      </div>
    </>
  );
}

function MonthView({
  cards, tagMap, onOpenDay, onEdit,
}: {
  cards: ViewCard[]; tagMap: Map<string, Tag>; onOpenDay: (day: number) => void; onEdit: (card: ViewCard) => void;
}) {
  const now = new Date();
  const year = now.getFullYear();
  const month = now.getMonth();
  const firstDay = (new Date(year, month, 1).getDay() + 6) % 7;
  const daysInMonth = new Date(year, month + 1, 0).getDate();
  const daysInPrev = new Date(year, month, 0).getDate();
  const today = now.getDate();
  const dayLabels = ["一", "二", "三", "四", "五", "六", "日"];

  const cells: { day: number; other: boolean }[] = [];
  for (let i = firstDay - 1; i >= 0; i--) cells.push({ day: daysInPrev - i, other: true });
  for (let d = 1; d <= daysInMonth; d++) cells.push({ day: d, other: false });
  const remaining = 42 - cells.length;
  for (let n = 1; n <= remaining; n++) cells.push({ day: n, other: true });

  return (
    <>
      <div className="week-header">
        {dayLabels.map((l) => <div key={l} className="week-day">{l}</div>)}
      </div>
      <div className="month-grid">
        {cells.map((cell, idx) => {
          const isToday = !cell.other && cell.day === today;
          const dayScheduleCards = cards.filter((s) => s.day === cell.day);
          return (
            <div
              key={idx}
              className={`month-cell${cell.other ? " other-month" : ""}${isToday ? " today-cell" : ""}`}
              onClick={() => { if (!cell.other) onOpenDay(cell.day); }}
            >
              <div className="month-cell-date">{cell.day}</div>
              {dayScheduleCards.slice(0, 3).map((sc) => {
                const color = sc.tagIds.length > 0 ? (sc.tagColors[0] ?? "var(--text-muted)") : "var(--text-muted)";
                return (
                  <div
                    key={sc.id}
                    className="month-event"
                    style={{ background: `${color}30`, color }}
                    onClick={(e) => { e.stopPropagation(); onEdit(sc); }}
                  >
                    {sc.title}
                  </div>
                );
              })}
              {dayScheduleCards.length > 3 && (
                <div style={{ fontSize: 9, color: "var(--text-muted)", marginTop: 2 }}>
                  +{dayScheduleCards.length - 3} 更多
                </div>
              )}
            </div>
          );
        })}
      </div>
    </>
  );
}

function TimelineView({
  cards, tagMap, filterKw, onFilterChange, showArchived,
  onAdvance, onArchive, onUnarchive, onEdit, onDelete, onOpenDetails,
}: {
  cards: ViewCard[]; tagMap: Map<string, Tag>;
  filterKw: string; onFilterChange: (v: string) => void;
  showArchived: boolean;
  onAdvance: (id: string) => void; onArchive: (id: string) => void; onUnarchive: (id: string) => void;
  onEdit: (card: ViewCard) => void; onDelete: (id: string) => void; onOpenDetails: (card: ViewCard) => void;
}) {
  const sorted = [...cards].sort((a, b) => timeToMinutes(a.time) - timeToMinutes(b.time));

  if (sorted.length === 0) {
    return (
      <div className="timeline-view">
        <div className="empty-state" style={{ marginTop: 40 }}>
          <div className="empty-state-icon">🔍</div>
          <span>没有匹配的日程</span>
        </div>
      </div>
    );
  }

  return (
    <div className="timeline-view">
      <div className="timeline-line" />
      {sorted.map((s) => {
        const color = s.tagIds.length > 0 ? (s.tagColors[0] ?? "var(--text-muted)") : "var(--text-muted)";
        return (
          <div key={s.id} className="timeline-item">
            <div className="timeline-date">{s.time}</div>
            <div className="timeline-dot" style={{ borderColor: color }} />
            <div className="timeline-card-wrap">
              <ScheduleCardView
                card={s} tagMap={tagMap} showGrabHandle={false}
                {...{ onAdvance, onArchive, onUnarchive, onEdit, onDelete, onOpenDetails }}
              />
            </div>
          </div>
        );
      })}
    </div>
  );
}

function DetailsDrawer({
  card, details, detailInput, onDetailInputChange, onAddDetail,
  onClose, onToggleDetail,
}: {
  card: ViewCard; details: ScheduleDetail[];
  detailInput: string; onDetailInputChange: (v: string) => void;
  onAddDetail: () => void;
  onClose: () => void;
  onToggleDetail: (idx: number) => void;
}) {
  return (
    <>
      <div className="drawer-overlay open" onClick={onClose} />
      <div className="details-drawer open">
        <div className="details-drawer-head">
          <div>
            <div className="details-drawer-title">{card.title}</div>
            <div className="details-drawer-sub">
              {formatDateByDay(card.day)} {card.time}{card.endTime ? ` – ${card.endTime}` : ""}
              <span className={`sched-status-badge ${STATUS_CLASSES[card.statusLabel] ?? ""}`}>
                {card.statusLabel}
              </span>
            </div>
          </div>
          <button className="details-drawer-close" onClick={onClose}>✕</button>
        </div>
        <div className="details-drawer-body">
          <div className="details-drawer-list">
            {details.length === 0 && (
              <div className="details-drawer-empty">暂无明细项</div>
            )}
            {details.map((d, i) => {
              const ds = d.statusTagId ?? "created";
              return (
                <div key={d.id} className="details-drawer-item">
                  <input
                    className="dd-desc"
                    value={d.title}
                    readOnly
                  />
                  <div className="dd-status">
                    {["created", "in_progress", "completed"].map((st) => (
                      <button
                        key={st}
                        className={`dd-status-btn dd-${st}${ds === st ? " checked" : ""}`}
                        onClick={() => onToggleDetail(i)}
                      >
                        {st === "created" ? "待办" : st === "in_progress" ? "进行中" : "完成"}
                      </button>
                    ))}
                  </div>
                </div>
              );
            })}
          </div>
          <div className="details-drawer-add">
            <input
              className="dd-desc"
              value={detailInput}
              onChange={(e) => onDetailInputChange(e.target.value)}
              placeholder="添加明细..."
              onKeyDown={(e) => { if (e.key === "Enter") onAddDetail(); }}
            />
            <button className="toolbar-btn toolbar-btn-primary" onClick={onAddDetail}>添加</button>
          </div>
        </div>
      </div>
    </>
  );
}

function DayDrawer({
  day, cards, tagMap, onClose, onAdvance, onArchive, onEdit, onDelete, onOpenDetails,
}: {
  day: number; cards: ViewCard[]; tagMap: Map<string, Tag>;
  onClose: () => void;
  onAdvance: (id: string) => void; onArchive: (id: string) => void;
  onEdit: (card: ViewCard) => void; onDelete: (id: string) => void; onOpenDetails: (card: ViewCard) => void;
}) {
  const nowHr = new Date().getHours();
  const labels = ["日", "一", "二", "三", "四", "五", "六"];
  const d = new Date(new Date().getFullYear(), new Date().getMonth(), day);
  const dayLabel = labels[d.getDay()];

  return (
    <>
      <div className="drawer-overlay open" onClick={onClose} />
      <div className="right-drawer open">
        <div className="right-drawer-head">
          <h4>{day}日 周{dayLabel} <span>{cards.length} 项日程</span></h4>
          <button className="right-drawer-close" onClick={onClose}>✕</button>
        </div>
        <div className="details-drawer-body">
          {Array.from({ length: 24 }, (_, h) => {
            const hr = pad2(h) + ":00";
            const hrCards = cards.filter((c) => timeToMinutes(c.time) >= h * 60 && timeToMinutes(c.time) < (h + 1) * 60);
            const isNow = h === nowHr;
            return (
              <div key={h} className={`time-slot${isNow ? " now-slot" : ""}`}>
                <span className="time-label">{hr}</span>
                {isNow && <div className="slot-now-indicator" />}
                {hrCards.map((c) => (
                  <ScheduleCardView
                    key={c.id} card={c} tagMap={tagMap} showGrabHandle={false}
                    onAdvance={onAdvance} onArchive={onArchive} onUnarchive={() => {}}
                    onEdit={onEdit} onDelete={onDelete} onOpenDetails={onOpenDetails}
                  />
                ))}
              </div>
            );
          })}
        </div>
      </div>
    </>
  );
}
