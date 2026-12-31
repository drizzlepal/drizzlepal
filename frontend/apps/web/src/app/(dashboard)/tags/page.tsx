import { fetchTagCategoryTree, fetchTags } from "@/lib/client/apis/tag-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { TagsClient } from "./components/tags-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "标签管理" };

interface TagsSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
  category?: string;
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

  const [tree, result, allTagsResult] = await Promise.all([
    fetchTagCategoryTree(),
    fetchTags({
      page,
      size,
      keyword: keyword || undefined,
      categoryId: categoryId || undefined,
    }),
    fetchTags({ page: 1, size: 1000 }),
  ]);

  return (
    <TagsClient
      tree={tree}
      initialRecords={result.records}
      allTags={allTagsResult.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
      initialCategoryId={categoryId}
    />
  );
}
