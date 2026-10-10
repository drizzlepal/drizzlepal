import { fetchProviders } from "@/lib/agentic-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { ProvidersClient } from "./components/providers-client";

interface ProvidersSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
}

export default async function ProvidersPage({
  searchParams,
}: {
  searchParams: Promise<ProvidersSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 10;
  const keyword = params.keyword ?? "";

  const result = await fetchProviders({
    page,
    size,
    keyword: keyword || undefined,
  });

  return (
    <ProvidersClient
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
    />
  );
}
