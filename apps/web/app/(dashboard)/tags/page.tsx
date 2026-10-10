import { fetchTagCategoryTree, fetchTags } from "@/lib/tag-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { RESOURCE_TAG_CATEGORY_ID } from "@workspace/domains-tag/domain";
import { TagsClient } from "./components/tags-client";

interface TagsSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
  category?: string;
  domain?: string;
}


export default async function TagsPage({
  searchParams,
}: {
  searchParams: Promise<TagsSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";
  const categoryId = params.category ?? "";
  const domain = params.domain ?? "";

  const [domainsTree, tree, result] = await Promise.all([
    // 领域清单：资源标签(cat-res)的子分类
    fetchTagCategoryTree(RESOURCE_TAG_CATEGORY_ID),
    // 分类树：选中领域时只查该领域子树，否则查整棵树
    fetchTagCategoryTree(domain || undefined),
    fetchTags({
      page,
      size,
      keyword: keyword || undefined,
      categoryId: categoryId || domain || undefined,
    }),
  ]);
  const domains = domainsTree[0]?.children ?? [];

  return (
    <TagsClient
      domains={domains}
      tree={tree}
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
      initialCategoryId={categoryId}
      initialDomain={domain}
    />
  );
}
