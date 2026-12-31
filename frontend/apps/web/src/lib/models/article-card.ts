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
  /** 标签下的公开文章数。 */
  count: number;
  /** 这些文章的阅读热度合计（heat_score 求和）。 */
  views?: number;
  /** 综合热度分（0~1），越高越热。 */
  score?: number;
}

/**
 * 标签热度权重：阅读量占 6 成、文章数占 4 成。
 *
 * <p>
 * 两项都先做 log1p 归一化再线性加权：阅读量长尾极重（一篇爆款能把标签顶到天上去），
 * 取对数后「10 次 vs 1000 次」不会直接压死「3 篇 vs 30 篇」这种文章数维度，
 * 同时仍保留「更热者更前」的单调性。
 * </p>
 */
const TAG_HEAT_VIEW_WEIGHT = 0.6;
const TAG_HEAT_COUNT_WEIGHT = 0.4;

/**
 * 从公开内容聚合标签，并计算综合热度分。
 *
 * @param contents 公开口径内容（含 tags 与 heatScore）
 * @returns 按热度降序的标签列表；同分时按文章数、名称排序，保证 SSR 稳定
 */
export function toTagPills(contents: Content[]): TagPill[] {
  const pills = new Map<string, TagPill>();
  for (const content of contents) {
    const views = content.heatScore ?? 0;
    for (const tag of content.tags ?? []) {
      const existing = pills.get(tag.id);
      if (existing) {
        existing.count += 1;
        existing.views = (existing.views ?? 0) + views;
      } else {
        pills.set(tag.id, {
          id: tag.id,
          name: tag.name,
          color: tag.color,
          count: 1,
          views,
        });
      }
    }
  }

  const list = [...pills.values()];
  const maxViews = Math.max(1, ...list.map((pill) => pill.views ?? 0));
  const maxCount = Math.max(1, ...list.map((pill) => pill.count));
  for (const pill of list) {
    const viewScore = Math.log1p(pill.views ?? 0) / Math.log1p(maxViews);
    const countScore = Math.log1p(pill.count) / Math.log1p(maxCount);
    pill.score =
      TAG_HEAT_VIEW_WEIGHT * viewScore + TAG_HEAT_COUNT_WEIGHT * countScore;
  }

  return list.sort(
    (a, b) =>
      (b.score ?? 0) - (a.score ?? 0) ||
      b.count - a.count ||
      (b.views ?? 0) - (a.views ?? 0) ||
      a.name.localeCompare(b.name, "zh-Hans-CN"),
  );
}

/** 标签云最多展示的行数（区块数）。 */
export const TAG_CLOUD_MAX_BLOCKS = 5;

/** 每行最多展示的标签数（超出部分横向滚动循环）。 */
export const TAG_CLOUD_PER_BLOCK = 10;

/**
 * 把热度降序的标签切成若干区块：第 0 块最热，越靠后越冷。
 *
 * <p>
 * 采用「按排名连续切块」而不是「按分数区间分桶」：后者在只有少数标签够热时会
 * 产生空行，前者能保证前 N 名稳定出现在前几行，且行内顺序也是从热到冷。
 * </p>
 *
 * @param pills      toTagPills 的结果（已按热度降序）
 * @param maxBlocks  最多几行，默认 {@link TAG_CLOUD_MAX_BLOCKS}
 * @param perBlock   每行最多几个标签，默认 {@link TAG_CLOUD_PER_BLOCK}
 * @returns 区块数组，按热度从高到低
 */
export function buildTagCloudBlocks(
  pills: TagPill[],
  maxBlocks: number = TAG_CLOUD_MAX_BLOCKS,
  perBlock: number = TAG_CLOUD_PER_BLOCK,
): TagPill[][] {
  const capacity = maxBlocks * perBlock;
  const visible = pills.slice(0, capacity);
  const blocks: TagPill[][] = [];
  for (let index = 0; index < visible.length; index += perBlock) {
    blocks.push(visible.slice(index, index + perBlock));
  }
  return blocks;
}
