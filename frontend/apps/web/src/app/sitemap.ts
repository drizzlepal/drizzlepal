import { MetadataRoute } from "next";

import { getAllBlogPosts } from "@/lib/data/blog-data";

/**
 * sitemap.xml：供搜索引擎发现站点全部可公开页面。
 *
 * 静态页面：
 * - / 首页
 * - /login 登录页
 *
 * 动态页面：
 * - /blog/[slug] 博客文章（静态数据，随构建时生成）
 *
 * 仪表盘页面需登录，不纳入 sitemap。
 */
export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const siteUrl =
    process.env.NEXT_PUBLIC_SITE_URL ?? "http://localhost:3000";

  const staticUrls: MetadataRoute.Sitemap = [
    {
      url: `${siteUrl}/`,
      lastModified: new Date(),
      changeFrequency: "daily",
      priority: 1,
    },
    {
      url: `${siteUrl}/login`,
      lastModified: new Date(),
      changeFrequency: "monthly",
      priority: 0.5,
    },
  ];

  const blogUrls: MetadataRoute.Sitemap = getAllBlogPosts().map((post) => ({
    url: `${siteUrl}/blog/${post.slug}`,
    lastModified: new Date(post.date),
    changeFrequency: "monthly",
    priority: 0.8,
  }));

  return [...staticUrls, ...blogUrls];
}
