// Article card view model + mapping helper.
// Shared by the home RSC (initial page) and the client feed (appended pages)
// so the card shape has a single source of truth.

import type { Content } from "@workspace/domains-content/domain";

export interface ArticleCard {
  slug: string;
  title: string;
  summary: string;
  /** Pre-formatted date string (yyyy年M月d日) — keeps SSR markup stable. */
  date: string;
  tags: string[];
  readingMinutes: number;
}

function formatDate(date: string): string {
  return new Intl.DateTimeFormat("zh-CN", {
    year: "numeric",
    month: "long",
    day: "numeric",
  }).format(new Date(date));
}

export function toArticleCard(content: Content): ArticleCard {
  return {
    slug: content.id,
    title: content.title,
    summary: content.summary,
    date: formatDate(content.createdAt),
    tags: content.tags?.map((t) => t.name) ?? [],
    readingMinutes: Math.ceil((content.body?.length ?? 0) / 200),
  };
}

export function isPublished(content: Content): boolean {
  return content.status === "PUBLISHED";
}
