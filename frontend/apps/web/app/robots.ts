import { MetadataRoute } from "next";

/**
 * robots.txt：引导搜索引擎爬虫。
 *
 * - 允许公开页面（首页、登录页、博客、文章、分享页）
 * - 禁止登录后才可见的仪表盘、后台 API、内部资源
 * - 指向 sitemap.xml 供爬虫发现全部可公开页面
 */
export default function robots(): MetadataRoute.Robots {
  const siteUrl =
    process.env.NEXT_PUBLIC_SITE_URL ?? "http://localhost:3000";

  return {
    rules: [
      {
        userAgent: "*",
        allow: [
          "/",
          "/login",
          "/blog/",
          "/article/",
          "/share/",
        ],
        disallow: [
          "/dashboard/",
          "/api/",
          "/_next/",
          "/_vercel/",
        ],
      },
    ],
    sitemap: `${siteUrl}/sitemap.xml`,
  };
}
