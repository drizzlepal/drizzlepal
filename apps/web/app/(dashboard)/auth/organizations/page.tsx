import { fetchOrganizationTree, fetchOrganizations } from "@/lib/admin-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { OrganizationClient } from "./components/organization-client";

interface OrganizationsSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
}


export default async function OrganizationsPage({
  searchParams,
}: {
  searchParams: Promise<OrganizationsSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";

  const [result, tree] = await Promise.all([
    fetchOrganizations({
      page,
      size,
      keyword: keyword || undefined,
    }),
    fetchOrganizationTree(),
  ]);

  return (
    <OrganizationClient
      tree={tree}
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
    />
  );
}
