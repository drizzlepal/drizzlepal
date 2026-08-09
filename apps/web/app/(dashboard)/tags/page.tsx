"use client";

import * as React from "react";
import {
  ChevronRight,
  FolderTree,
  Inbox,
  Pencil,
  Plus,
  Tag as TagIcon,
  Trash2,
} from "lucide-react";
import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { useConfirm } from "@workspace/ui/components/confirm";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { Input } from "@workspace/ui/components/input";
import { Pagination } from "@workspace/ui/components/pagination";
import { ResizableContainer } from "@workspace/ui/components/resizable-container";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Textarea } from "@workspace/ui/components/textarea";
import { Tree, type TreeNode } from "@workspace/ui/components/Tree";
import { toast } from "@workspace/ui/lib/sonner";
import { cn } from "@workspace/ui/lib/utils";
import { AdminToolbar } from "@/components/auth/admin-toolbar";
import {
  createTag,
  createTagCategory,
  deleteTag,
  deleteTagCategory,
  fetchTagCategoryTree,
  fetchTags,
  updateTag,
  updateTagCategory,
} from "@/lib/tag-api";
import type { Tag, TagCategory, TagCategoryTreeNode } from "@/lib/models";

interface CategoryFormState {
  name: string;
  parentId: string;
  sort: string;
  description: string;
}

interface TagFormState {
  name: string;
  categoryId: string;
  color: string;
  description: string;
}

interface CategoryTreeData {
  id: string;
  name: string;
  parentId?: string | null;
  sort?: number;
  description?: string | null;
  isRoot?: boolean;
}

const ROOT_VALUE = "__root__";
const ALL_CATEGORIES = "__all__";

const EMPTY_CATEGORY_FORM: CategoryFormState = {
  name: "",
  parentId: ROOT_VALUE,
  sort: "0",
  description: "",
};

const EMPTY_TAG_FORM: TagFormState = {
  name: "",
  categoryId: "",
  color: "",
  description: "",
};

function flattenCategoryOptions(
  nodes: TagCategoryTreeNode[],
  depth = 0,
): Array<{ value: string; label: string }> {
  return nodes.flatMap((node) => [
    { value: node.id, label: `${"　".repeat(depth)}${node.name}` },
    ...flattenCategoryOptions(node.children, depth + 1),
  ]);
}

function flattenCategoryIds(nodes: TagCategoryTreeNode[]): string[] {
  return nodes.flatMap((node) => [node.id, ...flattenCategoryIds(node.children)]);
}

function toTreeData(nodes: TagCategoryTreeNode[]): TreeNode<CategoryTreeData>[] {
  return nodes.map((node) => ({
    key: node.id,
    data: {
      id: node.id,
      name: node.name,
      parentId: node.parentId,
      sort: node.sort,
      description: node.description,
    },
    children: toTreeData(node.children),
  }));
}

export default function TagsPage() {
  const [records, setRecords] = React.useState<Tag[]>([]);
  const [total, setTotal] = React.useState(0);
  const [page, setPage] = React.useState(1);
  const [size, setSize] = React.useState(20);
  const [keywordInput, setKeywordInput] = React.useState("");
  const [keyword, setKeyword] = React.useState("");
  const [loading, setLoading] = React.useState(false);
  const [reloadFlag, setReloadFlag] = React.useState(0);

  const [tree, setTree] = React.useState<TagCategoryTreeNode[]>([]);
  const [selectedCategoryKey, setSelectedCategoryKey] = React.useState(ALL_CATEGORIES);

  const [tagDialogOpen, setTagDialogOpen] = React.useState(false);
  const [tagSaving, setTagSaving] = React.useState(false);
  const [editingTag, setEditingTag] = React.useState<Tag | null>(null);
  const [tagForm, setTagForm] = React.useState<TagFormState>(EMPTY_TAG_FORM);

  const [categoryDialogOpen, setCategoryDialogOpen] = React.useState(false);
  const [categorySaving, setCategorySaving] = React.useState(false);
  const [editingCategory, setEditingCategory] = React.useState<TagCategory | null>(null);
  const [categoryForm, setCategoryForm] = React.useState<CategoryFormState>(
    EMPTY_CATEGORY_FORM,
  );

  const { confirm, ConfirmDialog } = useConfirm();

  const loadTree = React.useCallback(() => {
    fetchTagCategoryTree()
      .then((nextTree) => {
        setTree(nextTree);
        setSelectedCategoryKey((current) =>
          current !== ALL_CATEGORIES && !flattenCategoryIds(nextTree).includes(current)
            ? ALL_CATEGORIES
            : current,
        );
      })
      .catch(() => setTree([]));
  }, []);

  React.useEffect(() => {
    loadTree();
  }, [loadTree]);

  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      setKeyword(keywordInput);
    }, 400);
    return () => window.clearTimeout(timer);
  }, [keywordInput]);

  React.useEffect(() => {
    let cancelled = false;
    setLoading(true);
    fetchTags({
      page,
      size,
      keyword: keyword || undefined,
      categoryId: selectedCategoryKey === ALL_CATEGORIES ? undefined : selectedCategoryKey,
    })
      .then((result) => {
        if (cancelled) return;
        setRecords(result.records);
        setTotal(result.total);
        setPage(result.page);
        setSize(result.size);
      })
      .catch(() => {
        if (cancelled) return;
        setRecords([]);
        setTotal(0);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [keyword, page, reloadFlag, selectedCategoryKey, size]);

  const reload = React.useCallback(() => setReloadFlag((value) => value + 1), []);

  const categoryOptions = React.useMemo(() => flattenCategoryOptions(tree), [tree]);

  const categoryName = React.useMemo(() => {
    const map = new Map<string, string>();
    const visit = (nodes: TagCategoryTreeNode[]) => {
      nodes.forEach((node) => {
        map.set(node.id, node.name);
        visit(node.children);
      });
    };
    visit(tree);
    return (id?: string | null) => (id ? map.get(id) ?? id : "-");
  }, [tree]);

  const selectedCategoryLabel = React.useMemo(() => {
    if (selectedCategoryKey === ALL_CATEGORIES) return "全部分类";
    return categoryName(selectedCategoryKey);
  }, [categoryName, selectedCategoryKey]);

  const categoryTreeData = React.useMemo<TreeNode<CategoryTreeData>[]>(
    () => [
      {
        key: ALL_CATEGORIES,
        data: { id: ALL_CATEGORIES, name: "全部标签", isRoot: true },
        children: toTreeData(tree),
      },
    ],
    [tree],
  );

  const availableParentOptions = React.useMemo(() => {
    const options = categoryOptions;
    return editingCategory
      ? options.filter((option) => option.value !== editingCategory.id)
      : options;
  }, [categoryOptions, editingCategory]);

  const openCreateCategory = React.useCallback(
    (parentId?: string) => {
      setEditingCategory(null);
      setCategoryForm({
        ...EMPTY_CATEGORY_FORM,
        parentId: parentId && parentId !== ALL_CATEGORIES ? parentId : ROOT_VALUE,
      });
      setCategoryDialogOpen(true);
    },
    [],
  );

  const openEditCategory = React.useCallback((category: TagCategory) => {
    setEditingCategory(category);
    setCategoryForm({
      name: category.name,
      parentId: category.parentId ?? ROOT_VALUE,
      sort: String(category.sort ?? 0),
      description: category.description ?? "",
    });
    setCategoryDialogOpen(true);
  }, []);

  const openCreateTag = React.useCallback(() => {
    setEditingTag(null);
    setTagForm({
      ...EMPTY_TAG_FORM,
      categoryId:
        selectedCategoryKey !== ALL_CATEGORIES
          ? selectedCategoryKey
          : categoryOptions[0]?.value ?? "",
    });
    setTagDialogOpen(true);
  }, [categoryOptions, selectedCategoryKey]);

  const openEditTag = React.useCallback((tag: Tag) => {
    setEditingTag(tag);
    setTagForm({
      name: tag.name,
      categoryId: tag.categoryId,
      color: tag.color ?? "",
      description: tag.description ?? "",
    });
    setTagDialogOpen(true);
  }, []);

  const handleSaveCategory = async () => {
    const payload = {
      name: categoryForm.name,
      parentId: categoryForm.parentId === ROOT_VALUE ? null : categoryForm.parentId,
      sort: Number(categoryForm.sort) || 0,
      description: categoryForm.description || null,
    };

    if (editingCategory) {
      await updateTagCategory(editingCategory.id, payload);
      toast.success("标签分类已更新");
    } else {
      await createTagCategory(payload);
      toast.success("标签分类已创建");
    }

    setCategoryDialogOpen(false);
    loadTree();
    reload();
  };

  const handleDeleteCategory = async (category: TagCategory) => {
    const ok = await confirm({
      title: "删除标签分类",
      description: `确定要删除标签分类「${category.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteTagCategory(category.id);
    toast.success("标签分类已删除");
    if (selectedCategoryKey === category.id) {
      setSelectedCategoryKey(ALL_CATEGORIES);
    }
    loadTree();
    reload();
  };

  const handleSaveTag = async () => {
    const payload = {
      name: tagForm.name,
      categoryId: tagForm.categoryId,
      color: tagForm.color || null,
      description: tagForm.description || null,
    };

    if (editingTag) {
      await updateTag(editingTag.id, payload);
      toast.success("标签已更新");
    } else {
      await createTag(payload);
      toast.success("标签已创建");
    }

    setTagDialogOpen(false);
    reload();
  };

  const handleDeleteTag = async (tag: Tag) => {
    const ok = await confirm({
      title: "删除标签",
      description: `确定要删除标签「${tag.name}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;
    await deleteTag(tag.id);
    toast.success("标签已删除");
    reload();
  };

  const canSubmitCategory = Boolean(categoryForm.name.trim());
  const canSubmitTag = Boolean(tagForm.name.trim() && tagForm.categoryId);

  return (
    <div className="flex h-full gap-4 p-4">
      <ResizableContainer
        direction="horizontal"
        defaultSize={30}
        minSize={25}
        className="shrink-0 overflow-hidden rounded-[1.25rem] border border-border/70 bg-card/70 shadow-sm backdrop-blur"
      >
        <div className="flex h-full flex-col p-4">
          <div className="flex shrink-0 items-center justify-between gap-3">
            <div>
              <h1 className="text-base font-semibold tracking-[-0.02em]">标签分类</h1>
              <p className="mt-1 text-sm text-muted-foreground">侧边树维护分类层级</p>
            </div>
            <Button size="sm" onClick={() => openCreateCategory(selectedCategoryKey)}>
              <Plus />
              新建
            </Button>
          </div>
          <div className="mt-4 flex min-h-0 flex-1 flex-col rounded-2xl border border-border/60 bg-background/70 p-2">
            {categoryTreeData[0]?.children?.length ? (
              <Tree
                data={categoryTreeData}
                selectedKey={selectedCategoryKey}
                defaultExpandLevel={2}
                onSelect={(node) => setSelectedCategoryKey(node.key)}
                aria-label="标签分类树"
                renderNode={({ node, isExpanded, isLeaf, isSelected, toggleExpand }) => {
                  const item = node.data;
                  const isRoot = item?.isRoot;
                  return (
                    <div
                      className={cn(
                        "group flex min-h-(--control-h-md) items-center gap-2 rounded-lg px-2 py-1.5 text-sm transition-colors",
                        isSelected ? "bg-accent text-accent-foreground" : "hover:bg-accent/50",
                      )}
                    >
                      <button
                        type="button"
                        className="inline-flex size-5 items-center justify-center rounded-sm hover:bg-accent"
                        onClick={(event) => {
                          event.stopPropagation();
                          if (!isLeaf) toggleExpand();
                        }}
                      >
                        {!isLeaf ? (
                          <ChevronRight
                            className={cn("size-4 transition-transform", isExpanded && "rotate-90")}
                          />
                        ) : (
                          <span className="size-4" />
                        )}
                      </button>
                      {isRoot ? (
                        <TagIcon className="size-4 shrink-0 text-primary" />
                      ) : (
                        <FolderTree className="size-4 shrink-0 text-primary" />
                      )}
                      <span className="flex-1 truncate">{item?.name ?? node.key}</span>
                      {!isRoot ? (
                        <div className="flex items-center gap-0.5 opacity-0 transition-opacity group-hover:opacity-100">
                          <button
                            type="button"
                            className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-foreground"
                            onClick={(event) => {
                              event.stopPropagation();
                              openEditCategory(item as TagCategory);
                            }}
                          >
                            <Pencil className="size-3.5" />
                          </button>
                          <button
                            type="button"
                            className="inline-flex size-6 items-center justify-center rounded-md text-muted-foreground hover:bg-accent hover:text-destructive"
                            onClick={(event) => {
                              event.stopPropagation();
                              handleDeleteCategory(item as TagCategory).catch(() => undefined);
                            }}
                          >
                            <Trash2 className="size-3.5" />
                          </button>
                        </div>
                      ) : null}
                    </div>
                  );
                }}
              />
            ) : (
              <EmptyState
                icon={<FolderTree className="text-muted-foreground" />}
                title="暂无标签分类"
                description="先创建分类，再在右侧录入具体标签。"
              />
            )}
          </div>
        </div>
      </ResizableContainer>

      <section className="flex min-w-0 flex-1 flex-col gap-4">
        <AdminToolbar
          title="标签管理"
          description={`当前分类：${selectedCategoryLabel}`}
          keyword={keywordInput}
          onKeywordChange={(value) => {
            setKeywordInput(value);
            setPage(1);
          }}
          onCreate={openCreateTag}
          createLabel="新建标签"
          extra={
            selectedCategoryKey !== ALL_CATEGORIES ? (
              <Badge variant="secondary" className="h-10 rounded-full px-4 text-sm">
                {selectedCategoryLabel}
              </Badge>
            ) : null
          }
        />

        <Pagination className="shrink-0"
          total={total}
          page={page}
          pageSize={size}
          onPageChange={setPage}
          onPageSizeChange={(nextSize) => {
            setSize(nextSize);
            setPage(1);
          }}
        />

        <div className="min-h-0 flex-1">
          <Table containerClassName="h-full" className={records.length === 0 ? "h-full" : undefined}>
            <TableHeader>
              <TableRow>
                <TableHead>标签名称</TableHead>
                <TableHead>所属分类</TableHead>
                <TableHead>颜色</TableHead>
                <TableHead>描述</TableHead>
                <TableHead className="text-right">操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading && records.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5} className="text-center text-muted-foreground">
                    加载中…
                  </TableCell>
                </TableRow>
              ) : records.length === 0 ? (
                <TableRow className="h-full">
                  <TableCell colSpan={5} className="h-full p-0">
                    <EmptyState
                      icon={<Inbox className="text-muted-foreground" />}
                      title="暂无标签"
                      description="当前筛选下没有可展示的标签，试试切换分类或新建。"
                    />
                  </TableCell>
                </TableRow>
              ) : (
                records.map((tag) => (
                  <TableRow key={tag.id}>
                    <TableCell className="font-medium">{tag.name}</TableCell>
                    <TableCell>{categoryName(tag.categoryId)}</TableCell>
                    <TableCell>
                      {tag.color ? (
                        <div className="flex items-center gap-2">
                          <span
                            className="inline-flex size-3 shrink-0 rounded-full border border-border"
                            style={{ backgroundColor: tag.color }}
                          />
                          <span className="font-mono text-[0.75rem] text-muted-foreground">
                            {tag.color}
                          </span>
                        </div>
                      ) : (
                        <span className="text-muted-foreground">-</span>
                      )}
                    </TableCell>
                    <TableCell className="max-w-96 truncate text-muted-foreground">
                      {tag.description || "-"}
                    </TableCell>
                    <TableCell>
                      <div className="flex items-center justify-end gap-1">
                        <TableRowAction
                          icon={<Pencil />}
                          label="编辑"
                          tooltip="编辑"
                          onClick={() => openEditTag(tag)}
                        />
                        <TableRowAction
                          icon={<Trash2 />}
                          label="删除"
                          tooltip="删除"
                          className="text-destructive hover:text-destructive"
                          onClick={() => handleDeleteTag(tag)}
                        />
                      </div>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </div>
      </section>

      <Dialog open={categoryDialogOpen} onOpenChange={setCategoryDialogOpen}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>{editingCategory ? "编辑标签分类" : "新建标签分类"}</DialogTitle>
            <DialogDescription>
              {editingCategory
                ? `修改分类「${editingCategory.name}」的信息`
                : "创建新的标签分类并调整层级关系"}
            </DialogDescription>
          </DialogHeader>
          <div className="grid gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="tag-category-name">
                分类名称
              </label>
              <Input
                id="tag-category-name"
                placeholder="例如：工作类型"
                value={categoryForm.name}
                onChange={(event) =>
                  setCategoryForm((prev) => ({ ...prev, name: event.target.value }))
                }
              />
            </div>
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <label className="text-sm font-medium">上级分类</label>
                <Select
                  value={categoryForm.parentId}
                  onValueChange={(value) =>
                    setCategoryForm((prev) => ({ ...prev, parentId: value }))
                  }
                >
                  <SelectTrigger>
                    <SelectValue placeholder="选择上级分类" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value={ROOT_VALUE}>无上级（根节点）</SelectItem>
                    {availableParentOptions.map((option) => (
                      <SelectItem key={option.value} value={option.value}>
                        {option.label}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <label className="text-sm font-medium" htmlFor="tag-category-sort">
                  排序
                </label>
                <Input
                  id="tag-category-sort"
                  type="number"
                  inputMode="numeric"
                  value={categoryForm.sort}
                  onChange={(event) =>
                    setCategoryForm((prev) => ({ ...prev, sort: event.target.value }))
                  }
                />
              </div>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="tag-category-description">
                描述
              </label>
              <Textarea
                id="tag-category-description"
                placeholder="补充说明这个分类的使用场景"
                value={categoryForm.description}
                onChange={(event) =>
                  setCategoryForm((prev) => ({ ...prev, description: event.target.value }))
                }
              />
            </div>
          </div>
          <DialogFooter>
            <Button
              variant="outline"
              onClick={() => setCategoryDialogOpen(false)}
              disabled={categorySaving}
            >
              取消
            </Button>
            <Button
              onClick={() => {
                setCategorySaving(true);
                handleSaveCategory()
                  .catch((error) => {
                    toast.error("保存失败", {
                      description: error?.response?.data?.message ?? "请稍后重试",
                    });
                  })
                  .finally(() => setCategorySaving(false));
              }}
              disabled={categorySaving || !canSubmitCategory}
            >
              {categorySaving ? "保存中…" : "保存"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <Dialog open={tagDialogOpen} onOpenChange={setTagDialogOpen}>
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>{editingTag ? "编辑标签" : "新建标签"}</DialogTitle>
            <DialogDescription>
              {editingTag ? `修改标签「${editingTag.name}」的信息` : "创建新的业务标签并归类"}
            </DialogDescription>
          </DialogHeader>
          <div className="grid gap-4">
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="tag-name">
                标签名称
              </label>
              <Input
                id="tag-name"
                placeholder="例如：现场支持"
                value={tagForm.name}
                onChange={(event) =>
                  setTagForm((prev) => ({ ...prev, name: event.target.value }))
                }
              />
            </div>
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <label className="text-sm font-medium">所属分类</label>
                <Select
                  value={tagForm.categoryId}
                  onValueChange={(value) =>
                    setTagForm((prev) => ({ ...prev, categoryId: value }))
                  }
                >
                  <SelectTrigger>
                    <SelectValue placeholder="选择标签分类" />
                  </SelectTrigger>
                  <SelectContent>
                    {categoryOptions.map((option) => (
                      <SelectItem key={option.value} value={option.value}>
                        {option.label}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <label className="text-sm font-medium" htmlFor="tag-color">
                  颜色
                </label>
                <Input
                  id="tag-color"
                  placeholder="例如：#3b82f6"
                  value={tagForm.color}
                  onChange={(event) =>
                    setTagForm((prev) => ({ ...prev, color: event.target.value }))
                  }
                />
              </div>
            </div>
            <div className="space-y-2">
              <label className="text-sm font-medium" htmlFor="tag-description">
                描述
              </label>
              <Textarea
                id="tag-description"
                placeholder="描述这个标签适用的业务场景"
                value={tagForm.description}
                onChange={(event) =>
                  setTagForm((prev) => ({ ...prev, description: event.target.value }))
                }
              />
            </div>
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setTagDialogOpen(false)} disabled={tagSaving}>
              取消
            </Button>
            <Button
              onClick={() => {
                setTagSaving(true);
                handleSaveTag()
                  .catch((error) => {
                    toast.error("保存失败", {
                      description: error?.response?.data?.message ?? "请稍后重试",
                    });
                  })
                  .finally(() => setTagSaving(false));
              }}
              disabled={tagSaving || !canSubmitTag}
            >
              {tagSaving ? "保存中…" : "保存"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <ConfirmDialog />
    </div>
  );
}
