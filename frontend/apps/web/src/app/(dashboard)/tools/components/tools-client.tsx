"use client";

// 工具箱页：左侧栏为分类快捷筛选 + 工具标签云，右侧常驻搜索栏 + 卡片网格无限滚动。
// 窄屏（<md）时侧栏隐藏，筛选控件以内联形式出现在搜索栏下方。左上有管理入口
// （按 api.admin.tools.create / api.admin.tools.update 动作级资源码显隐），点击卡片从底部开抽屉。

import * as React from "react";
import { useRouter } from "next/navigation";

import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import { Search, Settings2, Tags, Wrench, X } from "lucide-react";

import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  TOOL_CATEGORIES,
  TOOL_CATEGORY_LABELS,
  type Tool,
  type ToolCategory,
  type ToolTag,
} from "@workspace/domains-tool/domain";
import type { ToolTagTreeNode } from "@workspace/domains-tool/domain";
import {
  EMPTY_TOOL_FORM,
  type ToolFormState,
} from "@workspace/domains-tool/application";
import { fetchToolPage, fetchToolTagTree, type ToolWithIcon } from "@/lib/client/apis/tool-api";
import { useHasResource } from "@/components/permission";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { ToolCard } from "./tool-card";
import { ToolPanel } from "./tool-panel";
import { ToolAdminDialog } from "./tool-admin-dialog";

interface ToolsClientProps {
  initialTools: ToolWithIcon[];
  initialTotal: number;
}

const PAGE_SIZE = 24;

/** 判断是否还能继续加载：已加载数量不超过总数时，才认为有下一页。 */
function hasMore(loaded: number, total: number) {
  return loaded < total;
}

// ==================== 侧栏筛选控件（侧栏与窄屏内联复用） ====================

interface FilterControlsProps {
  category: ToolCategory | "";
  onCategoryChange: (category: ToolCategory | "") => void;
  tags: ToolTag[];
  activeTagIds: string[];
  onToggleTag: (tagId: string) => void;
  onClearTags: () => void;
}

function CategoryList({ category, onCategoryChange }: Pick<FilterControlsProps, "category" | "onCategoryChange">) {
  return (
    <div className="flex flex-col gap-1">
      <button
        type="button"
        className={cn(
          "flex items-center rounded-lg px-3 py-1.5 text-dp-sm transition-colors",
          category === ""
            ? "bg-accent text-accent-foreground"
            : "text-muted-foreground hover:bg-accent/50 hover:text-foreground",
        )}
        onClick={() => onCategoryChange("")}
      >
        全部
      </button>
      {TOOL_CATEGORIES.map((item) => (
        <button
          key={item}
          type="button"
          className={cn(
            "flex items-center rounded-lg px-3 py-1.5 text-dp-sm transition-colors",
            category === item
              ? "bg-accent text-accent-foreground"
              : "text-muted-foreground hover:bg-accent/50 hover:text-foreground",
          )}
          onClick={() => onCategoryChange(category === item ? "" : item)}
        >
          {TOOL_CATEGORY_LABELS[item]}
        </button>
      ))}
    </div>
  );
}

function TagCloud({ tags, activeTagIds, onToggleTag, onClearTags }: Omit<FilterControlsProps, "category" | "onCategoryChange">) {
  return (
    <div className="flex flex-wrap gap-2">
      {tags.map((tag) => {
        const active = activeTagIds.includes(tag.id);
        return (
          <button
            key={tag.id}
            type="button"
            onClick={() => onToggleTag(tag.id)}
            className={cn(
              "rounded-full border px-2.5 py-0.5 text-[0.6875rem] transition-colors",
              active ? "border-transparent text-[color:var(--background)]" : "text-muted-foreground hover:text-foreground",
            )}
            style={
              active && tag.color
                ? { backgroundColor: tag.color }
                : tag.color
                  ? { borderColor: tag.color, color: tag.color }
                  : undefined
            }
          >
            {tag.name}
          </button>
        );
      })}
      {activeTagIds.length > 0 ? (
        <Button variant="link" size="sm" className="h-auto px-1 py-0 text-dp-sm" onClick={onClearTags}>
          清空
        </Button>
      ) : null}
    </div>
  );
}

// ==================== 主组件 ====================

export function ToolsClient({ initialTools, initialTotal }: ToolsClientProps) {
  const router = useRouter();

  // 管理入口权限：新建走 api.admin.tools.create，编辑走 api.admin.tools.update，
  // 弹窗同时承载两者，因此任一具备即显示入口（Permission 只支持单码，这里用或关系）。
  const canCreateTool = useHasResource("api.admin.tools.create");
  const canUpdateTool = useHasResource("api.admin.tools.update");
  const canManageTools = canCreateTool || canUpdateTool;

  const [keyword, setKeyword] = React.useState("");
  const [debouncedKeyword, setDebouncedKeyword] = React.useState("");
  const [category, setCategory] = React.useState<ToolCategory | "">("");
  const [activeTagIds, setActiveTagIds] = React.useState<string[]>([]);
  const [tagOptions, setTagOptions] = React.useState<ToolTag[]>([]);

  const [tools, setTools] = React.useState<ToolWithIcon[]>(initialTools);
  const [total, setTotal] = React.useState(initialTotal);
  const [page, setPage] = React.useState(1);
  const [loading, setLoading] = React.useState(false);

  const [activeTool, setActiveTool] = React.useState<Tool | null>(null);
  const [adminOpen, setAdminOpen] = React.useState(false);
  const [adminEditingId, setAdminEditingId] = React.useState<string | null>(null);
  const [adminForm, setAdminForm] = React.useState<ToolFormState>(EMPTY_TOOL_FORM);

  const loadingRef = React.useRef(false);
  const sentinelRef = React.useRef<HTMLDivElement | null>(null);

  // 登录用户资源码可能滞后：挂载后主动刷新一次，保证管理入口及时出现。
  React.useEffect(() => {
    router.refresh();
  }, [router]);

  // 拉取「工具相关」类别下的扁平时签，用于标签筛选与管理表单。
  React.useEffect(() => {
    let cancelled = false;
    fetchToolTagTree()
      .then((tree) => {
        if (cancelled) return;
        const flat: ToolTag[] = [];
        const walk = (nodes: ToolTagTreeNode[]) => {
          for (const node of nodes) {
            flat.push(...node.tags);
            if (node.children.length > 0) walk(node.children);
          }
        };
        walk(tree);
        setTagOptions(flat);
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, []);

  // 防抖搜索词。
  React.useEffect(() => {
    const timer = window.setTimeout(() => setDebouncedKeyword(keyword.trim()), 300);
    return () => window.clearTimeout(timer);
  }, [keyword]);

  // 筛选条件变化后重置并重新拉第一页。
  React.useEffect(() => {
    let cancelled = false;
    loadingRef.current = true;

    fetchToolPage({
      page: 1,
      size: PAGE_SIZE,
      keyword: debouncedKeyword || undefined,
      category: category || undefined,
      tagIds: activeTagIds.length > 0 ? activeTagIds : undefined,
    })
      .then((result) => {
        if (cancelled) return;
        setTools(result.records);
        setTotal(result.total);
        setPage(1);
      })
      .catch((error) => {
        if (!cancelled) toast.error(getErrorMessage(error, "加载工具失败"));
      })
      .finally(() => {
        if (!cancelled) loadingRef.current = false;
      });

    return () => {
      cancelled = true;
    };
  }, [debouncedKeyword, category, activeTagIds]);

  const loadMore = React.useCallback(async () => {
    if (loadingRef.current) return;
    if (!hasMore(tools.length, total)) return;
    loadingRef.current = true;
    setLoading(true);
    try {
      const nextPage = page + 1;
      const result = await fetchToolPage({
        page: nextPage,
        size: PAGE_SIZE,
        keyword: debouncedKeyword || undefined,
        category: category || undefined,
        tagIds: activeTagIds.length > 0 ? activeTagIds : undefined,
      });
      setTools((prev) => [...prev, ...result.records]);
      setTotal(result.total);
      setPage(nextPage);
    } catch (error) {
      toast.error(getErrorMessage(error, "加载更多失败"));
    } finally {
      loadingRef.current = false;
      setLoading(false);
    }
  }, [activeTagIds, category, debouncedKeyword, page, tools.length, total]);

  // 无限滚动监听哨兵元素（面向视口即可，内部滚动容器的裁剪会被 IntersectionObserver 计入）。
  React.useEffect(() => {
    const sentinel = sentinelRef.current;
    if (!sentinel) return;

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          void loadMore();
        }
      },
      { rootMargin: "200px" },
    );
    observer.observe(sentinel);
    return () => observer.disconnect();
  }, [loadMore]);

  const refresh = React.useCallback(() => {
    setPage(1);
    fetchToolPage({
      page: 1,
      size: PAGE_SIZE,
      keyword: debouncedKeyword || undefined,
      category: category || undefined,
      tagIds: activeTagIds.length > 0 ? activeTagIds : undefined,
    })
      .then((result) => {
        setTools(result.records);
        setTotal(result.total);
      })
      .catch(() => undefined);
  }, [activeTagIds, category, debouncedKeyword]);

  const toggleTag = React.useCallback((tagId: string) => {
    setActiveTagIds((prev) =>
      prev.includes(tagId) ? prev.filter((id) => id !== tagId) : [...prev, tagId],
    );
  }, []);

  const openAdminCreate = React.useCallback(() => {
    setAdminEditingId(null);
    setAdminForm(EMPTY_TOOL_FORM);
    setAdminOpen(true);
  }, []);

  const openAdminEdit = React.useCallback((tool: Tool) => {
    setAdminEditingId(tool.id);
    setAdminForm({
      code: tool.code,
      name: tool.name,
      description: tool.description ?? "",
      category: tool.category,
      icon: tool.icon ?? "",
      enabled: tool.enabled,
      sortOrder: tool.sortOrder ?? 0,
      tagIds: tool.tags?.map((tag) => tag.id) ?? [],
    });
    setAdminOpen(true);
  }, []);

  const showEmpty = !loading && tools.length === 0;

  const filterControls = (layout: "sidebar" | "inline") =>
    layout === "sidebar" ? (
      <CategoryList category={category} onCategoryChange={setCategory} />
    ) : (
      <div className="flex flex-wrap items-center gap-2">
        {(["", ...TOOL_CATEGORIES] as (ToolCategory | "")[]).map((item) => (
          <Button
            key={item || "all"}
            variant={category === item ? "secondary" : "ghost"}
            size="sm"
            className="h-7 rounded-full px-3 text-dp-sm"
            onClick={() => setCategory(item)}
          >
            {item === "" ? "全部" : TOOL_CATEGORY_LABELS[item]}
          </Button>
        ))}
      </div>
    );

  return (
    <div className="flex h-full min-h-0 w-full overflow-hidden bg-(--bg) p-4">
      {/* 左侧栏：分类 + 标签云（窄屏隐藏） */}
      <aside className="relative hidden shrink-0 flex-col overflow-hidden rounded-[1.25rem] border-r border-border bg-card/50 backdrop-blur-xl lg:flex lg:w-60">
        <div className="flex h-14 shrink-0 items-center gap-2 border-b border-border/60 px-4 text-sm font-medium tracking-[-0.01em]">
          <Wrench className="size-4 shrink-0 text-primary" />
          <span className="truncate">工具箱</span>
        </div>

        <div className="flex min-h-0 flex-1 flex-col gap-4 overflow-y-auto px-3 py-4">
          <section>
            <p className="px-3 pb-2 text-muted-foreground text-xs">分类</p>
            {filterControls("sidebar")}
          </section>

          <section className="min-h-0">
            <p className="flex items-center gap-1 px-3 pb-2 text-muted-foreground text-xs">
              <Tags className="size-3" />
              标签云
            </p>
            <TagCloud
              tags={tagOptions}
              activeTagIds={activeTagIds}
              onToggleTag={toggleTag}
              onClearTags={() => setActiveTagIds([])}
            />
            {tagOptions.length === 0 ? (
              <p className="px-3 text-muted-foreground text-xs">暂无标签</p>
            ) : null}
          </section>
        </div>

        <div className="shrink-0 border-t border-border/60 px-4 py-3 text-muted-foreground text-xs">
          共 {total} 个工具
        </div>
      </aside>

      {/* 右侧：常驻搜索 + 卡片无限滚动 */}
      <div className="flex min-h-0 min-w-0 flex-1 flex-col pl-0 lg:pl-4">
        <div className="shrink-0 space-y-2 pb-3">
          <div className="flex flex-col gap-2 md:flex-row md:items-center">
            <div className="relative flex-1 md:max-w-md">
              <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input
                value={keyword}
                onChange={(event) => setKeyword(event.target.value)}
                placeholder="搜索工具名称或描述"
                className="pl-9"
                aria-label="搜索工具"
              />
              {keyword ? (
                <Button
                  variant="ghost"
                  size="icon"
                  className="absolute top-1/2 right-1 h-7 w-7 -translate-y-1/2"
                  aria-label="清空搜索"
                  onClick={() => setKeyword("")}
                >
                  <X className="h-4 w-4" />
                </Button>
              ) : null}
            </div>
            {canManageTools ? (
              <Button variant="outline" onClick={openAdminCreate} className="shrink-0">
                <Settings2 className="h-4 w-4" />
                管理工具
              </Button>
            ) : null}
          </div>

          {/* 窄屏内联筛选（替代侧栏） */}
          <div className="flex flex-col gap-2 lg:hidden">
            {filterControls("inline")}
            {tagOptions.length > 0 ? (
              <TagCloud
                tags={tagOptions}
                activeTagIds={activeTagIds}
                onToggleTag={toggleTag}
                onClearTags={() => setActiveTagIds([])}
              />
            ) : null}
          </div>
        </div>

        <div className="min-h-0 flex-1 overflow-y-auto pr-1">
          {showEmpty ? (
            <EmptyState
              title="暂无工具"
              description="换个关键词或调整筛选条件试试。"
              icon={<Settings2 className="h-8 w-8" />}
            />
          ) : (
            <div className="grid grid-cols-[repeat(auto-fill,minmax(16rem,1fr))] gap-3">
              {tools.map((tool) => (
                <ToolCard key={tool.id} tool={tool} iconUrl={tool.iconUrl ?? undefined} onSelect={setActiveTool} />
              ))}
            </div>
          )}

          {hasMore(tools.length, total) ? (
            <div ref={sentinelRef} className="flex justify-center py-6">
              {loading ? (
                <Badge variant="secondary">加载中…</Badge>
              ) : (
                <Button variant="outline" onClick={() => void loadMore()}>
                  加载更多
                </Button>
              )}
            </div>
          ) : tools.length > 0 ? (
            <p className="py-6 text-center text-muted-foreground text-dp-sm">已加载全部 {total} 个工具</p>
          ) : null}
        </div>
      </div>

      <ToolPanel tool={activeTool} onClose={() => setActiveTool(null)} />

      {/* 管理弹窗：无新建/编辑权限时不挂载，避免触发管理端接口 */}
      {canManageTools ? (
        <ToolAdminDialog
          open={adminOpen}
          onOpenChange={setAdminOpen}
          editingId={adminEditingId}
          form={adminForm}
          onFormChange={setAdminForm}
          tagOptions={tagOptions}
          onEditTool={openAdminEdit}
          onCreateNew={openAdminCreate}
          onSaved={refresh}
        />
      ) : null}
    </div>
  );
}
