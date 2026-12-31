import { describe, expect, it } from "vitest";

import {
  TAG_CLOUD_MAX_BLOCKS,
  TAG_CLOUD_PER_BLOCK,
  buildTagCloudBlocks,
  toTagPills,
  type TagPill,
} from "@/lib/models/article-card";
import type { Content } from "@workspace/domains-content/domain";

function content(id: string, tagIds: string[], heatScore: number): Content {
  return {
    id,
    title: `t-${id}`,
    summary: "",
    body: "",
    bodyFormat: "PLAIN_TEXT",
    type: "ARTICLE",
    status: "PUBLISHED",
    visibility: "PUBLIC",
    ownerId: "admin",
    heatScore,
    tags: tagIds.map((tagId) => ({
      id: tagId,
      name: tagId.toUpperCase(),
      categoryId: "cat",
      color: "#000000",
    })),
  } as unknown as Content;
}

describe("toTagPills 热度算法", () => {
  it("阅读量高 + 文章多 的标签排更前", () => {
    // hot: 3 篇 × 100 阅；many: 5 篇 × 1 阅；cold: 1 篇 × 1 阅
    const pills = toTagPills([
      content("1", ["hot"], 100),
      content("2", ["hot"], 100),
      content("3", ["hot"], 100),
      content("4", ["many"], 1),
      content("5", ["many"], 1),
      content("6", ["many"], 1),
      content("7", ["many"], 1),
      content("8", ["many"], 1),
      content("9", ["cold"], 1),
    ]);

    expect(pills.map((pill) => pill.name)).toEqual(["HOT", "MANY", "COLD"]);
    expect(pills[0]!.views).toBe(300);
    expect(pills[0]!.count).toBe(3);
    expect(pills[1]!.count).toBe(5);
    // 分数落在 0~1，且单调递减
    for (const pill of pills) {
      expect(pill.score).toBeGreaterThanOrEqual(0);
      expect(pill.score).toBeLessThanOrEqual(1);
    }
    expect(pills[0]!.score!).toBeGreaterThan(pills[1]!.score!);
  });

  it("同一标签在多个内容里累加篇数与阅读量", () => {
    const pills = toTagPills([
      content("1", ["juc"], 10),
      content("2", ["juc", "netty"], 5),
    ]);

    const juc = pills.find((pill) => pill.name === "JUC")!;
    const netty = pills.find((pill) => pill.name === "NETTY")!;
    expect(juc.count).toBe(2);
    expect(juc.views).toBe(15);
    expect(netty.count).toBe(1);
    expect(netty.views).toBe(5);
  });

  it("无阅读量字段时按 0 处理，不产生 NaN", () => {
    const pills = toTagPills([content("1", ["a"], 0), content("2", ["b"], 0)]);

    expect(pills).toHaveLength(2);
    for (const pill of pills) {
      expect(Number.isNaN(pill.score)).toBe(false);
    }
  });
});

describe("buildTagCloudBlocks 分块", () => {
  const makePills = (count: number): TagPill[] =>
    Array.from({ length: count }, (_, index) => ({
      id: `t${index}`,
      name: `T${index}`,
      count: count - index,
      views: (count - index) * 10,
      score: 1 - index / Math.max(1, count),
    }));

  it("最多 5 个区块、每块最多 10 个标签，且顺序保持热度降序", () => {
    const blocks = buildTagCloudBlocks(makePills(120));

    expect(blocks).toHaveLength(TAG_CLOUD_MAX_BLOCKS);
    expect(blocks[0]).toHaveLength(TAG_CLOUD_PER_BLOCK);
    expect(blocks.flat()).toHaveLength(
      TAG_CLOUD_MAX_BLOCKS * TAG_CLOUD_PER_BLOCK,
    );
    const flat = blocks.flat();
    for (let i = 1; i < flat.length; i++) {
      expect(flat[i - 1]!.score!).toBeGreaterThanOrEqual(flat[i]!.score!);
    }
    expect(blocks[0]![0]!.name).toBe("T0");
  });

  it("标签不足时不会产生空区块", () => {
    const blocks = buildTagCloudBlocks(makePills(7));

    expect(blocks).toHaveLength(1);
    expect(blocks[0]).toHaveLength(7);
  });

  it("没有标签时返回空数组", () => {
    expect(buildTagCloudBlocks([])).toEqual([]);
  });
});
