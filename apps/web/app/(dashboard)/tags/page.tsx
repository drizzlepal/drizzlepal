import { fetchTagCategoryTree, fetchTags } from "@/lib/tag-api";
import { TagsClient } from "./components/tags-client";

interface TagsSearchParams {
  page?: string;
  size?: string;
  keyword?: string;
  category?: string;
}

function parsePositiveInt(value: string | undefined): number | null {
  if (!value) return null;
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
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

  const [tree, result] = await Promise.all([
    fetchTagCategoryTree(),
    fetchTags({
      page,
      size,
      keyword: keyword || undefined,
      categoryId: categoryId || undefined,
    }),
  ]);

  return (
    <TagsClient
      tree={tree}
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword}
      initialCategoryId={categoryId}
    />
  );
}
