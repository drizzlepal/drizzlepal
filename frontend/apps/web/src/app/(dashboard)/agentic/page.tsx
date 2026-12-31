import { fetchProviders, fetchSessions } from "@/lib/client/apis/agentic-api";
import { AgenticWorkspace } from "./components/agentic-workspace";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "智能体" };

export default async function AgenticPage() {
  const [providerResult, sessionResult] = await Promise.all([
    fetchProviders({ page: 1, size: 100 }),
    fetchSessions({ page: 1, size: 50, status: "ACTIVE" }),
  ]);
  return (
    <AgenticWorkspace
      initialProviders={providerResult.records}
      initialSessions={sessionResult.records}
    />
  );
}
