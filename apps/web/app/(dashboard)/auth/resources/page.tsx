import { fetchResources } from "@/lib/admin-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { ResourcesClient } from "./components/resources-client";

interface ResourcesSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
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

  const result = await fetchResources({
    page,
    size,
    keyword: keyword || undefined,
  });

  return (
    <ResourcesClient
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
    />
  );
}
