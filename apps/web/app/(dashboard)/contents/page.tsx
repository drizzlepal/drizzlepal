import { fetchContentPage, fetchContentTagTree } from "@/lib/content-api";
import type { ContentTagTreeNode, ContentType } from "@/lib/models";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { ContentsClient } from "./components/contents-client";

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

function asTagIds(value: string | string[] | undefined): string[] {
  const raw = Array.isArray(value) ? value[0] : value;
  if (!raw) return [];
  return raw
    .split(",")
    .map((item) => item.trim())
    .filter(Boolean);
}

function flattenTagTree(
  nodes: ContentTagTreeNode[],
  parentId?: string,
): TreeNodeData[] {
  const result: TreeNodeData[] = [];
  for (const node of nodes) {
    result.push({
      id: `cat:${node.id}`,
      name: node.name,
      parentId: parentId ? `cat:${parentId}` : undefined,
    });
    result.push(...flattenTagTree(node.children, node.id));
    for (const tag of node.tags) {
      result.push({
        id: `tag:${tag.id}`,
        name: tag.name,
        parentId: `cat:${node.id}`,
        color: tag.color ?? "",
      });
    }
  }
  return result;
}

export default async function ContentsPage({ searchParams }: PageProps) {
  const params = await searchParams;
  const keyword = asString(params.keyword) ?? undefined;
  const type = asContentType(asString(params.type));
  const tagIds = asTagIds(params.tagIds);
  const page = Math.max(1, Number(asString(params.page)) || 1);
  const size = Math.max(1, Number(asString(params.size)) || DEFAULT_SIZE);

  const [result, contentTagTree] = await Promise.all([
    fetchContentPage({
      page,
      size,
      type,
      tagIds: tagIds.length ? tagIds : undefined,
    }),
    fetchContentTagTree(),
  ]);

  return (
    <ContentsClient
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword ?? ""}
      initialType={type ?? null}
      initialTagIds={tagIds}
      contentTagTree={contentTagTree}
      tagTree={flattenTagTree(contentTagTree)}
    />
  );
}
