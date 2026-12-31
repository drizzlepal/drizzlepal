import { describe, expect, it } from "vitest";
import {
  formatBlogDate,
  getAllBlogPosts,
  getBlogPostBySlug,
} from "@/lib/data/blog-data";

describe("blog-data", () => {
  it("returns posts sorted newest first", () => {
    const posts = getAllBlogPosts();
    expect(posts.length).toBeGreaterThan(0);
    for (let i = 1; i < posts.length; i += 1) {
      const prev = posts[i - 1]!;
      const curr = posts[i]!;
      expect(prev.date >= curr.date).toBe(true);
    }
  });

  it("only exposes unique, non-empty slugs", () => {
    const posts = getAllBlogPosts();
    const slugs = new Set(posts.map((post) => post.slug));
    expect(slugs.size).toBe(posts.length);
    for (const post of posts) {
      expect(post.slug.trim()).not.toBe("");
      expect(post.title).not.toBe("");
    }
  });

  it("finds a post by slug", () => {
    const post = getBlogPostBySlug("jwt-exp-decoding-on-edge");
    expect(post?.title).toContain("JWT");
  });

  it("returns undefined for an unknown slug", () => {
    expect(getBlogPostBySlug("does-not-exist")).toBeUndefined();
  });

  it("formats ISO dates in Chinese locale", () => {
    expect(formatBlogDate("2026-09-08")).toContain("2026");
  });
});