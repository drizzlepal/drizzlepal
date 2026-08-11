import { fetchAllPermissions, fetchRoles } from "@/lib/admin-api";
import { RolesClient } from "./components/roles-client";

interface RolesSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
}

function parsePositiveInt(value: string | undefined): number | null {
  if (!value) return null;
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
}

export default async function RolesPage({
  searchParams,
}: {
  searchParams: Promise<RolesSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";

  const [result, permissions] = await Promise.all([
    fetchRoles({
      page,
      size,
      keyword: keyword || undefined,
    }),
    fetchAllPermissions(),
  ]);

  return (
    <RolesClient
      permissions={permissions}
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
    />
  );
}
