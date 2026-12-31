import { MarkdownContent } from "@workspace/ui/components/markdown-content";

/** 博客正文：服务端渲染（解析在 RSC 里完成，浏览器只收 HTML）。 */
export function BlogMarkdown({ value }: { value: string }) {
  return <MarkdownContent value={value} />;
}
