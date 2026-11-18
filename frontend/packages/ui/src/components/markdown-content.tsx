// 服务端 Markdown 正文渲染：解析在 RSC 里完成，浏览器只收 HTML。
//
// 原来的 markdown-preview 是客户端组件，正文解析（parseMarkdown）跑在浏览器主线程上，
// 一篇长文在 4× CPU 降速的真机上要几百毫秒，且 HTML 直到水合后才出现 —— 直接拖
// FCP/LCP。文章页和博客页改用这个服务端版本；后台编辑器的实时预览仍然用
// markdown-preview（它必须跟着输入变化在客户端重算）。

import { cn } from "../lib/utils";
import { parseMarkdown } from "../lib/markdown";
import { markdownStyles, markdownStylesAuto } from "../lib/markdown-styles";

export interface MarkdownContentProps {
  value: string;
  className?: string;
  theme?: "light" | "dark";
}

/**
 * 把正文里写死的后端绝对 URL（如 http://127.0.0.1:9005/api/contents/...）转成相对路径。
 *
 * <p>浏览器基于当前页面域名补全后，请求会经 Next.js rewrites 代理到后端，
 * 不再直连后端端口也不直连 MinIO。</p>
 *
 * @param markdown 原始 Markdown
 * @returns 去掉网关绝对前缀后的 Markdown
 */
function stripGatewayBase(markdown: string): string {
  const gatewayBase = process.env.NEXT_PUBLIC_GATEWAY_BASE_URL;
  if (!gatewayBase) {
    return markdown;
  }
  const base = gatewayBase.replace(/^https?:\/\//, "");
  const escaped = base.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  return markdown.replace(new RegExp(`https?://${escaped}`, "g"), "");
}

/** 服务端渲染的 Markdown 正文（无客户端 JS）。 */
export function MarkdownContent({ value, className, theme }: MarkdownContentProps) {
  const html = parseMarkdown(stripGatewayBase(value));
  return (
    <>
      <style dangerouslySetInnerHTML={{ __html: theme ? markdownStyles : markdownStylesAuto }} />
      <div
        className={cn("markdown-body", theme === "dark" && "dark", className)}
        dangerouslySetInnerHTML={{ __html: html }}
      />
    </>
  );
}
