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
  /** 阅读热度（后端 heat_score，GET 详情页自增）。 */
  heatScore?: number;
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
    heatScore: content.heatScore,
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

/**
 * 首页标签云 pill：从公开内容列表聚合 + 真实使用计数。
 * 标签树接口（/api/contents/tags/tree）要登录态，首页匿名场景改从公开口径
 * 内容自带 tags 聚合——只有出现在 ≥1 篇已发布公开内容上的标签才可筛（正在
 * 使用中的标签本来就随内容公开暴露，不新增信息面）。排序：计数降序 → 名称。
 */
export interface TagPill {
  id: string;
  name: string;
  color?: string | null;
  count: number;
}

export function toTagPills(contents: Content[]): TagPill[] {
  const pills = new Map<string, TagPill>();
  for (const content of contents) {
    for (const tag of content.tags ?? []) {
      const existing = pills.get(tag.id);
      if (existing) {
        existing.count += 1;
      } else {
        pills.set(tag.id, { id: tag.id, name: tag.name, color: tag.color, count: 1 });
      }
    }
  }
  return [...pills.values()].sort(
    (a, b) => b.count - a.count || a.name.localeCompare(b.name, "zh-Hans-CN"),
  );
}
