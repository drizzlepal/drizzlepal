import { fetchDataPermissionPolicies } from "@/lib/data-permission-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { fetchAllRoles, fetchAllResources } from "@/lib/admin-api";
import { fetchTagCategoryTree, fetchTags } from "@/lib/tag-api";
import { DataPermissionPoliciesClient } from "./components/data-permission-policies-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "数据权限策略" };

interface DataPermissionPoliciesSearchParams {
  page?: string;
  size?: string;
}

export default async function DataPermissionPoliciesPage({
  searchParams,
}: {
  searchParams: Promise<DataPermissionPoliciesSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;

  const [result, roles, resources] = await Promise.all([
    fetchDataPermissionPolicies({ page, size }),
    fetchAllRoles(),
    fetchAllResources(),
  ]);
  const [categories, tagsPage] = await Promise.all([
    fetchTagCategoryTree(),
    fetchTags({ page: 1, size: 1000 }),
  ]);

  return (
      <DataPermissionPoliciesClient
        roles={roles}
        resources={resources}
        categories={categories}
        tags={tagsPage.records}
        initialRecords={result.records}
        initialTotal={result.total}
        initialPage={result.page}
      initialSize={result.size}
    />
  );
}
