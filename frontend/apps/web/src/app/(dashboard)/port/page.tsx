import { fetchPorts } from "@/lib/client/apis/port-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { PortClient } from "./port-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "端口管理" };

interface SearchParams {
  page?: string;
  size?: string;
  keyword?: string;
  type?: string;
  category?: string;
  enabled?: string;
}

export default async function PortPage({
  searchParams,
}: {
  searchParams: Promise<SearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;
  const keyword = params.keyword ?? "";
  const type = params.type ?? "";
  const category = params.category ?? "";
  const enabled = params.enabled === "" ? undefined : params.enabled === "true";

  const ports = await fetchPorts({
    page,
    size,
    keyword: keyword || undefined,
    type: (type as "INTERNAL" | "EXTERNAL") || undefined,
    category: (category as "CRYPTO" | "ENCODING" | "HTTP" | "CRAWLER") || undefined,
    enabled,
  });

  return (
    <PortClient
      ports={ports.records}
      portsTotal={ports.total}
      page={page}
      size={size}
      keyword={keyword}
      type={type}
      category={category}
      enabled={enabled}
    />
  );
}