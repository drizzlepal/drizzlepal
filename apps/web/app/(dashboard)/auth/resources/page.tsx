import { fetchResources } from "@/lib/admin-api";
import { fetchTagCategoryTree, fetchTags } from "@/lib/tag-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import type { TreeNode } from "@workspace/ui/components/tree-select";
import type { CategoryTreeNode } from "./components/resources-sidebar";
import { ResourcesClient } from "./components/resources-client";

interface ResourcesSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
  category?: string;
}

interface SerializableTag {
  id: string;
  name: string;
  categoryId: string;
}

interface SerializableCategory {
  id: string;
  name: string;
  parentId?: string | null;
  children: SerializableCategory[];
}

function toSerializableCategories(
  nodes: Array<{ id: string; name: string; parentId?: string | null; children: unknown[] }>,
): SerializableCategory[] {
  return nodes.map((n) => ({
    id: n.id,
    name: n.name,
    parentId: n.parentId ?? null,
    children: toSerializableCategories(
      n.children as Array<{ id: string; name: string; parentId?: string | null; children: unknown[] }>,
    ),
  }));
}

function buildTagTree(
  categories: SerializableCategory[],
  tags: SerializableTag[],
): { tree: TreeNode[]; names: Record<string, string> } {
  const names: Record<string, string> = {};
  const tagByCategory = new Map<string, SerializableTag[]>();
  for (const tag of tags) {
    names[tag.id] = tag.name;
    const list = tagByCategory.get(tag.categoryId) ?? [];
    list.push(tag);
    tagByCategory.set(tag.categoryId, list);
  }
  const pushCategories = (items: SerializableCategory[]): TreeNode[] => {
    const nodes: TreeNode[] = [];
    for (const category of items) {
      const children = pushCategories(category.children);
      for (const tag of tagByCategory.get(category.id) ?? []) {
        children.push({
          id: `tag:${tag.id}`,
          label: tag.name,
        });
      }
      nodes.push({
        id: `cat:${category.id}`,
        label: category.name,
        children: children.length > 0 ? children : undefined,
      });
    }
    return nodes;
  };
  return { tree: pushCategories(categories), names };
}

function buildCategoryTree(categories: SerializableCategory[]): CategoryTreeNode[] {
  return categories.map((category) => ({
    id: category.id,
    name: category.name,
    children: buildCategoryTree(category.children),
  }));
}

export default async function ResourcesPage({
  searchParams,
}: {
  searchParams: Promise<ResourcesSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";
  const category = params.category ?? "";

  const [result, tagCategoryTree, tagsResult] = await Promise.all([
    fetchResources({
      page: 1,
      size: 1000,
      keyword: keyword || undefined,
    }),
    fetchTagCategoryTree(),
    fetchTags({ page: 1, size: 1000 }),
  ]);

  const serializableCategories = toSerializableCategories(
    tagCategoryTree as unknown as Array<{ id: string; name: string; parentId?: string | null; children: unknown[] }>,
  );
  const serializableTags: SerializableTag[] = tagsResult.records.map((t) => ({
    id: t.id,
    name: t.name,
    categoryId: t.categoryId,
  }));
  const { tree: tagTree, names: tagNames } = buildTagTree(serializableCategories, serializableTags);
  const categoryTree = buildCategoryTree(serializableCategories);

  const categoryIdByTag = new Map(serializableTags.map((t) => [t.id, t.categoryId]));
  const allResources = result.records;

  const counts: Record<string, number> = { __all: allResources.length };
  for (const resource of allResources) {
    if (resource.tagId) {
      const categoryId = categoryIdByTag.get(resource.tagId);
      if (categoryId) {
        counts[categoryId] = (counts[categoryId] ?? 0) + 1;
      }
    }
  }

  const visible = category
    ? allResources.filter(
        (resource) => resource.tagId && categoryIdByTag.get(resource.tagId) === category,
      )
    : allResources;
  const total = visible.length;
  const records = visible.slice((page - 1) * size, page * size);

  return (
    <ResourcesClient
      initialRecords={records}
      initialTotal={total}
      initialPage={page}
      initialSize={size}
      initialKeyword={keyword}
      category={category}
      categoryTree={categoryTree}
      counts={counts}
      tagTree={tagTree}
      tagNames={tagNames}
    />
  );
}