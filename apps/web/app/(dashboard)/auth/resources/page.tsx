import { fetchResources } from "@/lib/admin-api";
import { ResourcesClient } from "./components/resources-client";

interface ResourcesSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
}

function parsePositiveInt(value: string | undefined): number | null {
  if (!value) return null;
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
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
