import { fetchSchedulePage } from "@/lib/client/apis/schedule-api";
import { fetchScheduleTagTree } from "@/lib/client/apis/schedule-api";
import {
  asString,
  parseQueryDateTime,
} from "@workspace/commons/utils/parse";
import {
  endOfDay,
  startOfDay,
  toBackendDateTime,
} from "@workspace/commons/utils/date";
import { flattenTagTree } from "@workspace/business-ui/lib/tag-tree";
import { SchedulesClient } from "./components/schedules-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "日程管理" };

interface PageProps {
  searchParams: Promise<{ [key: string]: string | string[] | undefined }>;
}

const DEFAULT_SIZE = 20;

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
  const tagTree = flattenTagTree(scheduleTagTree);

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
