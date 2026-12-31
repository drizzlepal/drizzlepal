import { fetchMessages } from "@/lib/client/apis/message-api";
import { parsePositiveInt } from "@workspace/commons/utils/parse";
import { MessageList } from "@/components/message-list";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "消息中心" };

interface MessagesSearchParams {
  page?: string;
  size?: string;
}

/** 消息中心页面（RSC）。挂载时加载第 1 页站内消息，集成 MessageList 客户端组件。 */
export default async function MessagesPage({
  searchParams,
}: {
  searchParams: Promise<MessagesSearchParams>;
}) {
  const params = await searchParams;
  const page = parsePositiveInt(params.page) ?? 1;
  const size = parsePositiveInt(params.size) ?? 20;

  const result = await fetchMessages({ page, size });

  return (
    <div className="h-full">
      <MessageList
        initialMessages={result.records}
        initialTotal={result.total}
        initialPage={result.page}
        initialSize={result.size}
      />
    </div>
  );
}
