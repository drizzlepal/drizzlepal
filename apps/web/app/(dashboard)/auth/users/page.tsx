import { fetchAllRoles, fetchUsers } from "@/lib/admin-api";
import { UsersClient } from "./components/users-client";

interface UsersSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
}

function parsePositiveInt(value: string | undefined): number | null {
  if (!value) return null;
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
}

export default async function UsersPage({
  searchParams,
}: {
  searchParams: Promise<UsersSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";

  const [result, roles] = await Promise.all([
    fetchUsers({
      page,
      size,
      keyword: keyword || undefined,
    }),
    fetchAllRoles(),
  ]);

  return (
    <UsersClient
      roles={roles}
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
    />
  );
}
