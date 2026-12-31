import { fetchResources } from "@/lib/client/apis/admin-api";
import { fetchTagCategoryTree, fetchTags } from "@/lib/client/apis/tag-api";
import { RESOURCE_TAG_CATEGORY_ID } from "@workspace/domains-tag/domain";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import type { TreeNode } from "@workspace/ui/components/tree-select";
import {
  categoryFilterKey,
  tagFilterKey,
  type TagFilterTreeNode,
} from "@/lib/models/tag-filter";
import { ResourcesClient } from "./components/resources-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "资源管理" };

interface ResourcesSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
  /** 已选标签 id，逗号分隔（类别级联展开后仅存标签）。 */
  filter?: string;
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

function buildSidebarTree(
  categories: SerializableCategory[],
  tagByCategory: Map<string, SerializableTag[]>,
): TagFilterTreeNode[] {
  return categories.map((category) => ({
    id: category.id,
    name: category.name,
    children: buildSidebarTree(category.children, tagByCategory),
    tags: (tagByCategory.get(category.id) ?? []).map((tag) => ({
      id: tag.id,
      name: tag.name,
      color: tag.color,
    })),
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

function parseFilterTagIds(raw: string): string[] {
  return raw
    .split(",")
    .map((item) => item.trim())
    .filter(Boolean);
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
  const filterTagIds = parseFilterTagIds(params.filter ?? "");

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

  const tagByCategory = new Map<string, SerializableTag[]>();
  for (const tag of serializableTags) {
    for (const categoryId of tag.categoryIds) {
      if (!resTagDescendants.has(categoryId)) continue;
      const list = tagByCategory.get(categoryId) ?? [];
      list.push(tag);
      tagByCategory.set(categoryId, list);
    }
  }
  const sidebarTree = buildSidebarTree(resTagCategories, tagByCategory);

  const categoryIdsByTag = new Map(serializableTags.map((t) => [t.id, t.categoryIds]));
  const allResources = result.records;

  const counts: Record<string, number> = {};
  for (const resource of allResources) {
    if (!resource.tagId) continue;
    counts[tagFilterKey(resource.tagId)] = (counts[tagFilterKey(resource.tagId)] ?? 0) + 1;
    const tagCategoryIds = categoryIdsByTag.get(resource.tagId);
    if (!tagCategoryIds) continue;
    for (const [catId, descendants] of descendantMap) {
      if (!resTagDescendants.has(catId)) continue;
      if (tagCategoryIds.some((id) => descendants.includes(id))) {
        counts[categoryFilterKey(catId)] = (counts[categoryFilterKey(catId)] ?? 0) + 1;
      }
    }
  }

  const visible = filterTagIds.length
    ? allResources.filter((resource) => resource.tagId != null && filterTagIds.includes(resource.tagId))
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
      initialTagIds={filterTagIds}
      sidebarTree={sidebarTree}
      counts={counts}
      tagTree={tagTree}
      tagNames={tagNames}
      tagColors={tagColors}
    />
  );
}
