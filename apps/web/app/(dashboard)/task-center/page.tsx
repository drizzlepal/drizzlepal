import { fetchTaskDefinitions, fetchTaskExecutions } from "@/lib/taskcenter-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { TaskCenterClient } from "./task-center-client";

interface SearchParams {
  tab?: string;
  page?: string;
  size?: string;
  keyword?: string;
  status?: string;
}

export default async function TaskCenterPage({
  searchParams,
}: {
  searchParams: Promise<SearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";
  const status = params.status ?? "";
  const [definitions, executions] = await Promise.all([
    fetchTaskDefinitions({ page, size, keyword: keyword || undefined }),
    fetchTaskExecutions({ page, size, status: status || undefined }),
  ]);

  return (
    <TaskCenterClient
      definitions={definitions.records}
      definitionsTotal={definitions.total}
      executions={executions.records}
      executionsTotal={executions.total}
      page={page}
      size={size}
      keyword={keyword}
      status={status}
      activeTab={params.tab === "executions" ? "executions" : "definitions"}
    />
  );
}
