import { fetchAllPermissions, fetchRoles } from "@/lib/admin-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { RolesClient } from "./components/roles-client";

interface RolesSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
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
