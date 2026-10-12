import { fetchResources } from "@/lib/admin-api";
import { fetchTagCategoryTree, fetchTags } from "@/lib/tag-api";
import { RESOURCE_TAG_CATEGORY_ID } from "@workspace/domains-tag/domain";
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
  categoryIds: string[];
  color?: string | null;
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
): { tree: TreeNode[]; names: Record<string, string>; colors: Record<string, string | null> } {
  const names: Record<string, string> = {};
  const colors: Record<string, string | null> = {};
  const tagByCategory = new Map<string, SerializableTag[]>();
  for (const tag of tags) {
    names[tag.id] = tag.name;
    colors[tag.id] = tag.color ?? null;
    const categoryId = tag.categoryIds[0];
    if (!categoryId) continue;
    const list = tagByCategory.get(categoryId) ?? [];
    list.push(tag);
    tagByCategory.set(categoryId, list);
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
  return { tree: pushCategories(categories), names, colors };
}

function buildCategoryTree(categories: SerializableCategory[]): CategoryTreeNode[] {
  return categories.map((category) => ({
    id: category.id,
    name: category.name,
    children: buildCategoryTree(category.children),
  }));
}

function collectDescendantIds(category: SerializableCategory): string[] {
  const ids: string[] = [category.id];
  for (const child of category.children) {
    ids.push(...collectDescendantIds(child));
  }
  return ids;
}

function buildDescendantMap(categories: SerializableCategory[]): Map<string, string[]> {
  const map = new Map<string, string[]>();
  const visit = (nodes: SerializableCategory[]) => {
    for (const node of nodes) {
      map.set(node.id, collectDescendantIds(node));
      visit(node.children);
    }
  };
  visit(categories);
  return map;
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

  const descendantMap = buildDescendantMap(serializableCategories);
  const resTagDescendants = new Set(descendantMap.get(RESOURCE_TAG_CATEGORY_ID) ?? []);

  const allTags: SerializableTag[] = tagsResult.records.map((t) => ({
    id: t.id,
    name: t.name,
    categoryIds: t.categoryIds,
    color: t.color,
  }));
  const serializableTags = allTags.filter((t) =>
    t.categoryIds.some((id) => resTagDescendants.has(id)),
  );

  const findCategoryById = (
    categories: SerializableCategory[],
    id: string,
  ): SerializableCategory | null => {
    for (const cat of categories) {
      if (cat.id === id) return cat;
      const found = findCategoryById(cat.children, id);
      if (found) return found;
    }
    return null;
  };
  const resTagRoot = findCategoryById(serializableCategories, RESOURCE_TAG_CATEGORY_ID);
  const resTagCategories = resTagRoot ? [resTagRoot] : [];
  const { tree: tagTree, names: tagNames, colors: tagColors } = buildTagTree(resTagCategories, serializableTags);
  const categoryTree = buildCategoryTree(resTagCategories);

  const categoryIdsByTag = new Map(serializableTags.map((t) => [t.id, t.categoryIds]));
  const allResources = result.records;

  const counts: Record<string, number> = { __all: allResources.length };
  for (const resource of allResources) {
    if (resource.tagId) {
      const tagCategoryIds = categoryIdsByTag.get(resource.tagId);
      if (tagCategoryIds) {
        for (const [catId, descendants] of descendantMap) {
          if (tagCategoryIds.some((id) => descendants.includes(id))) {
            counts[catId] = (counts[catId] ?? 0) + 1;
          }
        }
      }
    }
  }

  const visible = category
    ? allResources.filter((resource) => {
        if (!resource.tagId) return false;
        const tagCategoryIds = categoryIdsByTag.get(resource.tagId);
        if (!tagCategoryIds) return false;
        const descendants = descendantMap.get(category);
        return (
          descendants?.some((id) => tagCategoryIds.includes(id)) ?? false
        );
      })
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
      tagColors={tagColors}
    />
  );
}