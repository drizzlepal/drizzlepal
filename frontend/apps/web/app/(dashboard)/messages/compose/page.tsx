import { MessageComposeClient } from "./compose-page-client";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;
export const metadata = { title: "发起消息" };

export default function MessageComposePage() {
  return <MessageComposeClient />;
}
