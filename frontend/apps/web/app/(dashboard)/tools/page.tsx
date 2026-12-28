import { redirect } from "next/navigation";

import { fetchToolPage } from "@/lib/tool-api";
import { fetchSessionAuthInfo } from "@/lib/session-auth-info";
import { ANONYMOUS_USER_ID } from "@workspace/domains-auth/domain";
import { ToolsClient } from "./components/tools-client";

const PAGE_SIZE = 24;

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "工具箱" };

export default async function ToolsPage() {
  // 登录守卫：未登录或仅以匿名访客身份访问时，重定向到登录页
  const authInfo = await fetchSessionAuthInfo();
  if (!authInfo || authInfo.userId === ANONYMOUS_USER_ID) {
    redirect("/login?reason=expired");
  }

  const { records, total } = await fetchToolPage({
    page: 1,
    size: PAGE_SIZE,
  });

  return <ToolsClient initialTools={records} initialTotal={total} />;
}
