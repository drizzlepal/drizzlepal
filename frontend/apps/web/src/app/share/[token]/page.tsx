import type { Metadata } from "next";
import { fetchSharedContent } from "@/lib/client/apis/content-api";
import { SharedContentView } from "./shared-content-view";

// Cache Components：本页读取运行时/未缓存数据，显式声明允许阻塞。
// 页面状态保持（类似 keep-alive）由 React <Activity> 提供，不依赖静态外壳。
export const instant = false;

interface SharePageProps {
  params: Promise<{ token: string }>;
}

// 分享页标题体现被分享内容的标题（走根布局模板：内容标题 · Drizzlepal）
export async function generateMetadata({
  params,
}: SharePageProps): Promise<Metadata> {
  const { token } = await params;
  try {
    const content = await fetchSharedContent(token);
    if (!content) return {};
    return {
      title: content.title,
      description: content.summary ?? undefined,
    };
  } catch {
    return {};
  }
}

export default async function SharePage({ params }: SharePageProps) {
  const { token } = await params;
  let content = null;
  try {
    content = await fetchSharedContent(token);
  } catch {
    content = null;
  }
  return <SharedContentView content={content} />;
}
