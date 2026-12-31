import { fetchAllResources, fetchPermissions } from "@/lib/client/apis/admin-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { PermissionsClient } from "./components/permissions-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "权限管理" };

interface PermissionsSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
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
