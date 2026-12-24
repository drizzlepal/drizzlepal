"use client";

import { MarkdownImageViewer } from "@workspace/ui/components/markdown-image-viewer";
import { CodeHighlighter } from "@workspace/ui/components/code-highlighter";

export interface MarkdownArticleViewProps {
  value: string;
  /** 外层容器额外类名（如弹窗内限制高度/滚动）。 */
  className?: string;
}

/**
 * Markdown 正文的统一展示封装（文章详情页与内容管理各预览弹窗共用）。
 *
 * - MarkdownImageViewer：渲染正文 + 图片点击全屏灯箱预览；
 *   不传 theme 时样式走 markdownStylesAuto（`.dark .markdown-body` 祖先选择器），
 *   亮暗自动跟随根节点 html 的 dark 类，无需调用方解析主题。
 * - CodeHighlighter：代码块语法高亮 + 右上角复制按钮（全局扫描，幂等）。
 * - 之前各处用 MarkdownPreview 自选 theme 的写法（外观 cookie / next-themes 各不相同），
 *   在「系统暗色 + 站点亮色」等场景容易错乱，统一收敛到这里。
 */
export function MarkdownArticleView({ value, className }: MarkdownArticleViewProps) {
  return (
    <div className={className}>
      <MarkdownImageViewer value={value} />
      <CodeHighlighter />
    </div>
  );
}
