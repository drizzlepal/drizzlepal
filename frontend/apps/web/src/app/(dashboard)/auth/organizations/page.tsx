import { fetchOrganizationTree, fetchOrganizations } from "@/lib/client/apis/admin-api";
import { fetchTagCategoryTree, fetchTags } from "@/lib/client/apis/tag-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { OrganizationClient } from "./components/organization-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "组织管理" };

interface OrganizationsSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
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
    children: toSerializableCategories(n.children as Array<{ id: string; name: string; parentId?: string | null; children: unknown[] }>),
  }));
}

function buildTagTree(
  categories: SerializableCategory[],
  tags: SerializableTag[],
): TreeNodeData[] {
  const nodes: TreeNodeData[] = [];
  const tagByCategory = new Map<string, SerializableTag[]>();
  for (const tag of tags) {
    const categoryId = tag.categoryIds[0];
    if (!categoryId) continue;
    const list = tagByCategory.get(categoryId) ?? [];
    list.push(tag);
    tagByCategory.set(categoryId, list);
  }
  const pushCategories = (items: SerializableCategory[], parentId?: string) => {
    for (const category of items) {
      nodes.push({
        id: `cat:${category.id}`,
        name: category.name,
        parentId: parentId ? `cat:${parentId}` : undefined,
      });
      if (category.children.length > 0) {
        pushCategories(category.children, category.id);
      }
      for (const tag of tagByCategory.get(category.id) ?? []) {
        nodes.push({
          id: `tag:${tag.id}`,
          name: tag.name,
          parentId: `cat:${category.id}`,
          color: tag.color ?? "",
        });
      }
    }
  };
  pushCategories(categories);
  return nodes;
}

export default async function OrganizationsPage({
  searchParams,
}: {
  searchParams: Promise<OrganizationsSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";

  const [result, tree, tagCategoryTree, tagsResult] = await Promise.all([
    fetchOrganizations({
      page,
      size,
      keyword: keyword || undefined,
    }),
    fetchOrganizationTree(),
    fetchTagCategoryTree(),
    fetchTags({ page: 1, size: 1000 }),
  ]);

  const serializableCategories = toSerializableCategories(
    tagCategoryTree as unknown as Array<{ id: string; name: string; parentId?: string | null; children: unknown[] }>,
  );
  const serializableTags: SerializableTag[] = tagsResult.records.map((t) => ({
    id: t.id,
    name: t.name,
    categoryIds: t.categoryIds,
    color: t.color,
  }));
  const tagTree = buildTagTree(serializableCategories, serializableTags);

  return (
    <OrganizationClient
      tree={tree}
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
      tagTree={tagTree}
    />
  );
}
