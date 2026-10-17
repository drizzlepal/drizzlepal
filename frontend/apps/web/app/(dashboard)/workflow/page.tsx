import { redirect } from "next/navigation";
import { fetchWorkflowDefinitions } from "@/lib/workflow-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { WorkflowClient } from "./workflow-client";

interface SearchParams {
  tab?: string;
  page?: string;
  size?: string;
  keyword?: string;
  status?: string;
}

export default async function WorkflowPage({
  searchParams,
}: {
  searchParams: Promise<SearchParams>;
}) {
  const params = await searchParams;

  // 旧 ?tab=instances 链接兼容跳转到子路由
  if (params.tab === "instances") {
    redirect("/workflow/instances");
  }

  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";
  const status = params.status ?? "";
  const definitions = await fetchWorkflowDefinitions({
    page,
    size,
    keyword: keyword || undefined,
    status: status || undefined,
  });

  return (
    <WorkflowClient
      definitions={definitions.records}
      definitionsTotal={definitions.total}
      page={page}
      size={size}
      keyword={keyword}
      status={status}
    />
  );
}
