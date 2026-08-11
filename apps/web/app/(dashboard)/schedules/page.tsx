import { fetchSchedulePage } from "@/lib/schedule-api";
import { fetchTagCategoryTree, fetchTags } from "@/lib/tag-api";
import type { TagCategoryTreeNode } from "@/lib/models";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { SchedulesClient } from "./components/schedules-client";
import {
  endOfDay,
  startOfDay,
  toBackendDateTime,
} from "./components/date-utils";

export const dynamic = "force-dynamic";

interface PageProps {
  searchParams: Promise<{ [key: string]: string | string[] | undefined }>;
}

const DEFAULT_SIZE = 20;

function asString(value: string | string[] | undefined): string | undefined {
  if (Array.isArray(value)) return value[0];
  return value;
}

function parseDateTime(value: string | undefined): Date | undefined {
  if (!value) return undefined;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? undefined : date;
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

export default async function SchedulesPage({ searchParams }: PageProps) {
  const params = await searchParams;
  const keyword = asString(params.keyword) ?? undefined;
  const page = Math.max(1, Number(asString(params.page)) || 1);
  const size = Math.max(1, Number(asString(params.size)) || DEFAULT_SIZE);
  const from = parseDateTime(asString(params.from));
  const to = parseDateTime(asString(params.to));

  const result = await fetchSchedulePage({
    page,
    size,
    keyword,
    startTime: from ? toBackendDateTime(startOfDay(from)) : undefined,
    endTime: to ? toBackendDateTime(endOfDay(to)) : undefined,
  });

  const tagsResult = await fetchTags({ page: 1, size: 500 });
  const tagTree = buildTagTree(
    await fetchTagCategoryTree(),
    tagsResult.records,
  );

  return (
    <SchedulesClient
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword ?? ""}
      initialFrom={from ? from.toISOString() : null}
      initialTo={to ? to.toISOString() : null}
      tagTree={tagTree}
    />
  );
}
