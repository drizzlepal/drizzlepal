"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { usePathname, useRouter } from "next/navigation";
import { getErrorMessage } from "@workspace/commons/errors";
import { Pagination } from "@workspace/ui/components/pagination";
import { useConfirm } from "@workspace/ui/components/confirm";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { Button } from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Archive, RefreshCw } from "lucide-react";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import {
  createContent,
  deleteContent,
  fetchContentById,
  fetchContentPage,
  purgeContentAttachment,
  reindexContentIndex,
  updateContent,
  publishContent,
  unpublishContent,
  archiveContent,
  unarchiveContent,
  uploadContentAttachment,
} from "@/lib/client/apis/content-api";
import type { Content, ContentAttachment, ContentTagTreeNode, ContentType } from "@workspace/domains-content/domain";
import { CONTENT_TYPES, CONTENT_TYPE_LABELS } from "@workspace/domains-content/domain";
import {
  TagFilterSidebar,
  tagFilterKey,
  toggleFilterKeys,
} from "@/components/tag-filter-sidebar";
import { Permission, useHasResource } from "@/components/permission";
import { ContentsTable, type ContentTransition } from "./contents-table";
import {
  ContentFormDialog,
  type PendingImageUpload,
} from "./content-form-dialog";
import { ContentDetailDialog } from "./content-detail-dialog";
import { ContentSearchDialog } from "./content-search-dialog";
import { ContentShareDialog } from "./content-share-dialog";
import { ContentRevisionsDialog } from "./content-revisions-dialog";
import { ContentAttachmentsClient } from "../../components/content-attachments-client";
import {
  toPayload,
  validateContentBody,
  type ContentFormState,
} from "@workspace/domains-content/application";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";

interface ContentsClientProps {
  initialRecords: Content[];
  initialTotal: number;
  initialPage: number;
  initialSize: number;
  initialKeyword: string;
  initialType: ContentType | null;
  initialTagIds: string[];
  contentTagTree: ContentTagTreeNode[];
  tagTree: TreeNodeData[];
}

function newIdempotencyKey(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return `${Date.now()}-${Math.random().toString(36).slice(2)}`;
}

export function ContentsClient({
  initialRecords,
  initialTotal,
  initialPage,
  initialSize,
  initialKeyword,
  initialType,
  initialTagIds,
  contentTagTree,
  tagTree,
}: ContentsClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const [isPending, startTransition] = React.useTransition();
  const [reindexing, setReindexing] = React.useState(false);
  const [attachmentsOpen, setAttachmentsOpen] = React.useState(false);

  /** 全量重建内容全文索引：ES 文档按库内全量内容重写（超管权限）。 */
  const handleReindex = React.useCallback(async () => {
    if (reindexing) {
      return;
    }
    setReindexing(true);
    try {
      const { indexed } = await reindexContentIndex();
      toast.success(`索引重建完成：本次更新 ${indexed} 条`);
    } catch (error) {
      toast.error(getErrorMessage(error));
    } finally {
      setReindexing(false);
    }
  }, [reindexing]);

  const page = initialPage;
  const size = initialSize;
  const keyword = initialKeyword;
  const type = initialType;

  const [keywordInput, setKeywordInput] = React.useState(initialKeyword);
  const [activeKeys, setActiveKeys] = React.useState<string[]>(
    initialTagIds.map(tagFilterKey),
  );

  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<Content | null>(null);
  const [saving, setSaving] = React.useState(false);
  /** 同步防重入锁：避免保存按钮在 React 状态更新前被连续点击触发多次创建。 */
  const savingRef = React.useRef(false);
  /** 新建内容幂等键：同一次弹窗会话内网络重试复用，后端按该键去重。 */
  const createIdempotencyKeyRef = React.useRef<string | null>(null);
  const [viewing, setViewing] = React.useState<Content | null>(null);
  const [searchOpen, setSearchOpen] = React.useState(false);
  const [searchLoading, setSearchLoading] = React.useState(false);
  const [searchResults, setSearchResults] = React.useState<Content[]>([]);
  const [sharing, setSharing] = React.useState<Content | null>(null);
  const [revisions, setRevisions] = React.useState<Content | null>(null);

  const { confirm, ConfirmDialog } = useConfirm();

  /** 新建内容按钮门禁：后端按 api.contents.create 校验。 */
  const canCreate = useHasResource("api.contents.create");

  React.useEffect(() => {
    setKeywordInput(keyword);
  }, [keyword]);

  React.useEffect(() => {
    setActiveKeys(initialTagIds.map(tagFilterKey));
  }, [initialTagIds]);

  const activeTagIds = React.useMemo(
    () =>
      activeKeys
        .map((key) => (key.startsWith("tag:") ? key.slice(4) : null))
        .filter((id): id is string => id !== null),
    [activeKeys],
  );

  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const params = new URLSearchParams();
      const entries: Record<string, string | number | null> = {
        type: type || null,
        tagIds: activeTagIds.length ? activeTagIds.join(",") : null,
        page: page === 1 ? null : page,
        size: size === 20 ? null : size,
        ...patch,
      };
      Object.entries(entries).forEach(([key, value]) => {
        if (value === null || value === "" || value === undefined) return;
        if (key === "page" && Number(value) === 1) return;
        if (key === "size" && Number(value) === 20) return;
        params.set(key, String(value));
      });
      const query = params.toString();
      startTransition(() => {
        router.replace(query ? `${pathname}?${query}` : pathname, {
          scroll: false,
        });
      });
    },
    [activeTagIds, page, pathname, router, size, type],
  );

  const handleFilterToggle = React.useCallback(
    (key: string) => {
      const next = toggleFilterKeys(contentTagTree, activeKeys, key);
      setActiveKeys(next);
      const nextTagIds = next
        .map((k) => (k.startsWith("tag:") ? k.slice(4) : null))
        .filter((id): id is string => id !== null);
      updateParams({ tagIds: nextTagIds.length ? nextTagIds.join(",") : null, page: 1 });
    },
    [activeKeys, contentTagTree, updateParams],
  );

  const handleClearTags = React.useCallback(() => {
    setActiveKeys([]);
    updateParams({ tagIds: null, page: 1 });
  }, [updateParams]);

  const refresh = React.useCallback(() => {
    startTransition(() => router.refresh());
  }, [router]);

  const handleSearch = React.useCallback(async () => {
    const nextKeyword = keywordInput.trim();
    if (!nextKeyword) {
      toast.error("请输入搜索关键词");
      return;
    }

    setSearchOpen(true);
    setSearchLoading(true);
    try {
      const result = await fetchContentPage({
        page: 1,
        size: 100,
        keyword: nextKeyword,
        type: type ?? undefined,
        tagIds: activeTagIds.length ? activeTagIds : undefined,
        search: true,
      });
      setSearchResults(result.records);
    } catch (error) {
      toast.error("搜索失败", {
        description: getErrorMessage(error, "请稍后重试"),
      });
    } finally {
      setSearchLoading(false);
    }
  }, [activeTagIds, keywordInput, type]);

  const openCreate = React.useCallback(() => {
    setEditing(null);
    createIdempotencyKeyRef.current = newIdempotencyKey();
    setDialogOpen(true);
  }, []);

  const openEdit = React.useCallback((content: Content) => {
    setEditing(content);
    createIdempotencyKeyRef.current = null;
    setDialogOpen(true);
  }, []);

  const handleSave = async (
    form: ContentFormState,
    pendingUploads: PendingImageUpload[] = [],
  ) => {
    const bodyError = validateContentBody(form);
    if (bodyError) {
      toast.error(bodyError);
      return;
    }
    // 正文中已删除的图片附件：归档不再被引用的附件（MinIO 对象保留，30 天后彻底删除）
    if (editing) {
      try {
        await deleteOrphanAttachments(editing.id, form.body, editing.attachments ?? []);
      } catch (error) {
        toast.error(getErrorMessage(error, "附件清理失败"));
      }
    }
    const payload = toPayload(form, Boolean(editing));
    const referencedPending = pendingUploads.filter((item) =>
      (payload.body ?? "").includes(item.placeholderUrl),
    );
    const resolvePendingImages = async (
      contentId: string,
      body: string,
    ): Promise<string> => {
      let resolvedBody = body;
      for (const item of referencedPending) {
        const attachment = await uploadContentAttachment(contentId, item.file);
        const rawUrl = `/api/contents/${contentId}/attachments/${attachment.id}/raw`;
        resolvedBody = resolvedBody.split(item.placeholderUrl).join(rawUrl);
      }
      return resolvedBody;
    };

    if (editing) {
      const resolvedBody = await resolvePendingImages(editing.id, payload.body ?? "");
      await updateContent(editing.id, { ...payload, body: resolvedBody });
      toast.success("内容已更新");
    } else {
      // 先创建内容拿到 contentId，再把新建时暂存的图片上传为附件并回写正文
      const created = await createContent(
        payload,
        createIdempotencyKeyRef.current ?? undefined,
      );
      if (referencedPending.length > 0) {
        const resolvedBody = await resolvePendingImages(
          created.id,
          payload.body ?? "",
        );
        await updateContent(created.id, { ...payload, body: resolvedBody });
      }
      createIdempotencyKeyRef.current = null;
      toast.success("内容已创建");
    }
    setDialogOpen(false);
    refresh();
  };

  /** 归档正文中已不再引用的附件（对比正文中 /api/contents/{id}/attachments/{aid}/raw 引用）。 */
  async function deleteOrphanAttachments(
    contentId: string,
    body: string,
    existingAttachments: ContentAttachment[],
  ) {
    const referencedIds = new Set<string>();
    const regex = new RegExp(`/api/contents/${contentId}/attachments/([^/]+)/raw`, "g");
    let match: RegExpExecArray | null;
    while ((match = regex.exec(body)) !== null) {
      if (match[1]) referencedIds.add(match[1]);
    }
    const toArchive = existingAttachments.filter((a) => !referencedIds.has(a.id));
    await Promise.all(
      toArchive.map((a) => purgeContentAttachment(contentId, a.id)),
    );
    if (toArchive.length > 0) {
      toast.success(`已彻底删除 ${toArchive.length} 个不再使用的附件（MinIO 对象已清理）`);
    }
  }

  const handleDelete = async (content: Content) => {
    const ok = await confirm({
      title: "删除内容",
      description: `确定要删除内容「${content.title}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteContent(content.id);
    toast.success("内容已删除");
    refresh();
  };

  const handleTransition = async (
    content: Content,
    action: ContentTransition,
  ) => {
    const labels: Record<ContentTransition, string> = {
      publish: "发布",
      unpublish: "取消发布",
      archive: "归档",
      unarchive: "恢复",
    };
    const ok = await confirm({
      title: `${labels[action]}内容`,
      description: `确定要${labels[action]}内容「${content.title}」吗？`,
      confirmText: labels[action],
    });
    if (!ok) return;
    const perform = {
      publish: publishContent,
      unpublish: unpublishContent,
      archive: archiveContent,
      unarchive: unarchiveContent,
    }[action];
    const updated = await perform(content.id);
    toast.success(`内容已${labels[action]}`);
    if (viewing?.id === content.id) setViewing(updated);
    refresh();
  };

  const reloadViewing = React.useCallback(() => {
    startTransition(() => router.refresh());
    if (viewing) {
      fetchContentById(viewing.id)
        .then(setViewing)
        .catch(() => undefined);
    }
  }, [router, viewing]);

  return (
    <div className="flex h-full min-h-0 gap-4 p-4">
      <TagFilterSidebar
        tree={contentTagTree}
        activeKeys={activeKeys}
        onToggle={handleFilterToggle}
        onClear={handleClearTags}
        defaultExpandLevel={3}
        resizable
        title="内容标签"
        description="按标签类别或标签筛选（多选为并集）"
        ariaLabel="内容标签树"
        emptyDescription="暂无可用标签"
      />

      <div className="flex min-h-0 min-w-0 flex-1 flex-col gap-4">
        <AdminToolbar
          title="内容管理"
          description="维护我的内容：类型、状态与可见性"
          keyword={keywordInput}
          onKeywordChange={setKeywordInput}
          onSearch={() => {
            handleSearch().catch(() => undefined);
          }}
          onCreate={openCreate}
          createLabel="新建内容"
          createAccess={canCreate}
          extra={
            <>
              <Permission resource="api.admin.content.reindex">
                <Button
                  variant="outline"
                  disabled={reindexing}
                  onClick={handleReindex}
                  title="把库里全部内容重新写入全文检索索引"
                >
                  <RefreshCw className={reindexing ? "animate-spin" : undefined} />
                  重建索引
                </Button>
              </Permission>
              <Permission resource="api.contents.attachment.manage">
                <Button
                  variant="outline"
                  onClick={() => setAttachmentsOpen(true)}
                  title="附件管理：查看全部附件、归档附件及恢复/彻底删除操作"
                >
                  <Archive className="size-4 mr-1" />
                  附件管理
                </Button>
              </Permission>
              <Select
              value={type ?? "all"}
              onValueChange={(value) =>
                updateParams({
                  type: value === "all" ? null : value,
                  page: 1,
                })
              }
            >
              <SelectTrigger className="w-32">
                <SelectValue placeholder="全部类型" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="all">全部类型</SelectItem>
                {CONTENT_TYPES.map((item) => (
                  <SelectItem key={item} value={item}>
                    {CONTENT_TYPE_LABELS[item]}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            </>
          }
        />

        <Pagination
          className="shrink-0"
          total={initialTotal}
          page={page}
          pageSize={size}
          onPageChange={(nextPage) => updateParams({ page: nextPage })}
          onPageSizeChange={(nextSize) => updateParams({ size: nextSize, page: 1 })}
        />

        <div className="min-h-0 flex-1">
          <ContentsTable
            records={initialRecords}
            loading={isPending}
            onView={setViewing}
            onEdit={openEdit}
            onDelete={(content) => {
              handleDelete(content).catch(() => undefined);
            }}
            onTransition={(content, action) => {
              handleTransition(content, action).catch(() => undefined);
            }}
          />
        </div>
      </div>

      <ContentFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        saving={saving}
        tagTree={tagTree}
        onSave={(form, pendingUploads) => {
          if (savingRef.current) {
            return;
          }
          savingRef.current = true;
          setSaving(true);
          handleSave(form, pendingUploads)
            .catch((error) => {
              toast.error("保存失败", {
                description: getErrorMessage(error, "请稍后重试"),
              });
            })
            .finally(() => {
              savingRef.current = false;
              setSaving(false);
            });
        }}
      />

      <ContentDetailDialog
        content={viewing}
        onClose={() => setViewing(null)}
        onShare={setSharing}
        onShowRevisions={setRevisions}
        onChanged={reloadViewing}
      />

      <ContentSearchDialog
        open={searchOpen}
        onOpenChange={setSearchOpen}
        keyword={keywordInput.trim()}
        loading={searchLoading}
        results={searchResults}
        onSelect={(content) => {
          setSearchOpen(false);
          setViewing(content);
        }}
      />

      <ContentShareDialog content={sharing} onClose={() => setSharing(null)} />

      <ContentRevisionsDialog
        content={revisions}
        onClose={() => setRevisions(null)}
        onReverted={() => {
          setRevisions(null);
          refresh();
        }}
      />

      <ConfirmDialog />

      <Permission resource="api.contents.attachment.manage">
        <Dialog open={attachmentsOpen} onOpenChange={setAttachmentsOpen}>
          <DialogContent className="flex h-[85vh] w-[85vw] flex-col sm:max-w-none overflow-y-auto">
            <DialogHeader>
              <DialogTitle>附件管理</DialogTitle>
              <DialogDescription>
                查看全部附件及其关联内容，对已归档附件执行恢复或立即彻底删除。归档附件将在 30 天后被后台自动彻底删除。
              </DialogDescription>
            </DialogHeader>
            <ContentAttachmentsClient />
            <DialogFooter>
              <Button variant="outline" onClick={() => setAttachmentsOpen(false)}>
                关闭
              </Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      </Permission>
    </div>
  );
}
