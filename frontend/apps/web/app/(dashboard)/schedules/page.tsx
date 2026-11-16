import { fetchSchedulePage } from "@/lib/schedule-api";
import { fetchScheduleTagTree } from "@/lib/schedule-api";
import type { ScheduleTagTreeNode } from "@workspace/domains-schedule/domain";
import {
  asString,
  parseQueryDateTime,
} from "@workspace/commons/utils/parse";
import {
  endOfDay,
  startOfDay,
  toBackendDateTime,
} from "@workspace/commons/utils/date";
import type { TreeNodeData } from "@workspace/ui/components/tree-select-multiple";
import { SchedulesClient } from "./components/schedules-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;

interface PageProps {
  searchParams: Promise<{ [key: string]: string | string[] | undefined }>;
}

const DEFAULT_SIZE = 20;

function buildTagTree(
  categories: ScheduleTagTreeNode[],
): TreeNodeData[] {
  const nodes: TreeNodeData[] = [];
  const pushCategories = (items: ScheduleTagTreeNode[], parentId?: string) => {
    for (const category of items) {
      nodes.push({
        id: `cat:${category.id}`,
        name: category.name,
        parentId: parentId ? `cat:${parentId}` : undefined,
      });
      if (category.children.length > 0) {
        pushCategories(category.children, category.id);
      }

      for (const tag of category.tags) {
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

export default async function SchedulesPage({ searchParams }: PageProps) {
  const params = await searchParams;
  const keyword = asString(params.keyword) ?? undefined;
  const page = Math.max(1, Number(asString(params.page)) || 1);
  const size = Math.max(1, Number(asString(params.size)) || DEFAULT_SIZE);
  const from = parseQueryDateTime(asString(params.from));
  const to = parseQueryDateTime(asString(params.to));

  const [result, scheduleTagTree] = await Promise.all([
    fetchSchedulePage({
      page,
      size,
      keyword,
      startTime: from ? toBackendDateTime(startOfDay(from)) : undefined,
      endTime: to ? toBackendDateTime(endOfDay(to)) : undefined,
    }),
    fetchScheduleTagTree(),
  ]);
  const tagTree = buildTagTree(scheduleTagTree);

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
