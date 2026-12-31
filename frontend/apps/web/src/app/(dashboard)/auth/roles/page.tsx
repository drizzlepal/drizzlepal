import { fetchAllPermissions, fetchRoles } from "@/lib/client/apis/admin-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { RolesClient } from "./components/roles-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "角色管理" };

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
