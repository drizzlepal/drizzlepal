import { fetchContentPage } from "@/lib/content-api";
import { fetchTagCategoryTree, fetchTags } from "@/lib/tag-api";
import type { TagCategoryTreeNode } from "@/lib/models";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { ContentsClient } from "./components/contents-client";
import type { ContentType } from "@/lib/models";

export const dynamic = "force-dynamic";

interface PageProps {
  searchParams: Promise<{ [key: string]: string | string[] | undefined }>;
}

const DEFAULT_SIZE = 20;

const CONTENT_TYPES: ContentType[] = [
  "NOTE",
  "ARTICLE",
  "DOCUMENT",
  "MULTIMEDIA",
];

function asString(value: string | string[] | undefined): string | undefined {
  if (Array.isArray(value)) return value[0];
  return value;
}

function asContentType(value: string | undefined): ContentType | undefined {
  return CONTENT_TYPES.includes(value as ContentType)
    ? (value as ContentType)
    : undefined;
}

function buildTagTree(
  categories: TagCategoryTreeNode[],
  tags: { id: string; name: string; categoryId: string; color?: string | null }[],
): TreeNodeData[] {
  const nodes: TreeNodeData[] = [];
  const pushCategories = (
    items: TagCategoryTreeNode[],
    parentId?: string,
  ) => {
    for (const category of items) {
      nodes.push({
        id: `cat:${category.id}`,
        name: category.name,
        parentId: parentId ? `cat:${parentId}` : undefined,
      });
      if (category.children.length > 0) {
        pushCategories(category.children, category.id);
      }
    }
  };
  pushCategories(categories);
  for (const tag of tags) {
    nodes.push({
      id: `tag:${tag.id}`,
      name: tag.name,
      parentId: `cat:${tag.categoryId}`,
      color: tag.color ?? "",
    });
  }
  return nodes;
}

export default async function ContentsPage({ searchParams }: PageProps) {
  const params = await searchParams;
  const keyword = asString(params.keyword) ?? undefined;
  const type = asContentType(asString(params.type));
  const page = Math.max(1, Number(asString(params.page)) || 1);
  const size = Math.max(1, Number(asString(params.size)) || DEFAULT_SIZE);

  const result = await fetchContentPage({
    page,
    size,
    keyword,
    type,
  });

  const tagsResult = await fetchTags({ page: 1, size: 500 });
  const tagTree = buildTagTree(
    await fetchTagCategoryTree(),
    tagsResult.records,
  );

  return (
    <ContentsClient
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword ?? ""}
      initialType={type ?? null}
      tagTree={tagTree}
    />
  );
}
