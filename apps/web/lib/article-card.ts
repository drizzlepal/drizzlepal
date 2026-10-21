// Article card view model + mapping helper.
// Shared by the home RSC (initial page) and the client feed (appended pages)
// so the card shape has a single source of truth.

import type { Content } from "@workspace/domains-content/domain";

export interface ArticleCard {
  slug: string;
  title: string;
  summary: string;
  /** 作者展示名（公开口径内容标注，缺失时不展示）。 */
  author?: string;
  /** Pre-formatted date string (yyyy年M月d日) — keeps SSR markup stable. */
  date: string;
  tags: string[];
  readingMinutes: number;
  /** ES 命中高亮（原始串，含 <em> 标记）；普通信息流为空。 */
  highlight?: {
    title?: string;
    summary?: string;
    body?: string;
  };
}

/** <em>…</em> 片段拆分结果：em 段落为命中词。 */
export interface HighlightSegment {
  text: string;
  em: boolean;
}

/**
 * 把含 <em></em> 标记的 ES 高亮串拆成纯文本片段。
 * 不用 dangerouslySetInnerHTML——其余 HTML 会被当成字面文本由 React 转义。
 */
export function parseHighlight(text: string): HighlightSegment[] {
  const tokens = text.split(/(<\/?em>)/g).filter((t) => t !== "");
  const segments: HighlightSegment[] = [];
  let open = false;
  for (const token of tokens) {
    if (token === "<em>") {
      open = true;
      continue;
    }
    if (token === "</em>") {
      open = false;
      continue;
    }
    const previous = segments[segments.length - 1];
    if (previous && previous.em === open) {
      previous.text += token;
    } else {
      segments.push({ text: token, em: open });
    }
  }
  return segments;
}

function formatDate(date: string): string {
  return new Intl.DateTimeFormat("zh-CN", {
    year: "numeric",
    month: "long",
    day: "numeric",
  }).format(new Date(date));
}

export function toArticleCard(content: Content): ArticleCard {
  const card: ArticleCard = {
    slug: content.id,
    title: content.title,
    summary: content.summary,
    date: formatDate(content.createdAt),
    tags: content.tags?.map((t) => t.name) ?? [],
    readingMinutes: Math.ceil((content.body?.length ?? 0) / 200),
  };
  if (content.authorName) {
    card.author = content.authorName;
  }
  if (content.highlight) {
    card.highlight = {
      ...(content.highlight.title ? { title: content.highlight.title } : {}),
      ...(content.highlight.summary ? { summary: content.highlight.summary } : {}),
      ...(content.highlight.body ? { body: content.highlight.body } : {}),
    };
  }
  return card;
}

export function isPublished(content: Content): boolean {
  return content.status === "PUBLISHED";
}
