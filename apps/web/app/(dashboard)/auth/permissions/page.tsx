import { fetchAllResources, fetchPermissions } from "@/lib/admin-api";
import { PermissionsClient } from "./components/permissions-client";

interface PermissionsSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
}

function parsePositiveInt(value: string | undefined): number | null {
  if (!value) return null;
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
}

export default async function PermissionsPage({
  searchParams,
}: {
  searchParams: Promise<PermissionsSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";

  const [result, resources] = await Promise.all([
    fetchPermissions({
      page,
      size,
      keyword: keyword || undefined,
    }),
    fetchAllResources(),
  ]);

  return (
    <PermissionsClient
      resources={resources}
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
    />
  );
}
