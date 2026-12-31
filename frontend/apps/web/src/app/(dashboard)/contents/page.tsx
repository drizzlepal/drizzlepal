import { fetchContentPage, fetchContentTagTree } from "@/lib/client/apis/content-api";
import { asContentType } from "@workspace/domains-content/domain";
import { asString, asTagIds } from "@workspace/commons/utils/parse";
import { ContentsClient } from "./components/contents-client";
import { flattenTagTree } from "@workspace/business-ui/lib/tag-tree";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "内容管理" };

interface PageProps {
  searchParams: Promise<{ [key: string]: string | string[] | undefined }>;
}

const DEFAULT_SIZE = 20;

export default async function ContentsPage({ searchParams }: PageProps) {
  const params = await searchParams;
  const keyword = asString(params.keyword) ?? undefined;
  const type = asContentType(asString(params.type));
  const tagIds = asTagIds(params.tagIds);
  const page = Math.max(1, Number(asString(params.page)) || 1);
  const size = Math.max(1, Number(asString(params.size)) || DEFAULT_SIZE);

  const [result, contentTagTree] = await Promise.all([
    fetchContentPage({
      page,
      size,
      type,
      tagIds: tagIds.length ? tagIds : undefined,
    }),
    fetchContentTagTree(),
  ]);

  return (
    <ContentsClient
      initialRecords={result.records}
      initialTotal={result.total}
      initialPage={result.page}
      initialSize={result.size}
      initialKeyword={keyword ?? ""}
      initialType={type ?? null}
      initialTagIds={tagIds}
      contentTagTree={contentTagTree}
      tagTree={flattenTagTree(contentTagTree)}
    />
  );
}
