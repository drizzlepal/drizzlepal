import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

/**
 * 全局路由权限守卫。
 *
 * 未登录用户（包括匿名访客）只能访问公开页面，其余页面一律重定向到登录页。
 * 这样避免在每个页面手动写登录守卫，路由权限在此统一收口。
 *
 * 公开页面白名单：
 * - / 首页
 * - /login 登录页
 * - /article/[id] 文章详情
 * - /blog/[slug] 博客详情
 * - /share/[token] 分享页面
 *
 * 其余所有路由（包括 /(dashboard)/**、/profile 等）均要求登录。
 */

// 需要登录才能访问的路由前缀。不在本列表中的路由默认放行。
const PROTECTED_PREFIXES = [
  "/dashboard",
  "/profile",
];

// 完全匹配的公开路由（精确匹配，不做前缀匹配）
const PUBLIC_PATHS = ["/", "/login"];

// 路径前缀公开（例如 /article/xxx, /blog/xxx, /share/xxx）
const PUBLIC_PREFIXES = ["/article/", "/blog/", "/share/"];

export async function middleware(request: NextRequest) {
  const { pathname } = request.nextUrl;

  // 1. 公开路径直接放行
  if (PUBLIC_PATHS.includes(pathname)) {
    return NextResponse.next();
  }

  // 2. 公开前缀直接放行（文章/博客/分享详情）
  if (PUBLIC_PREFIXES.some((prefix) => pathname.startsWith(prefix))) {
    return NextResponse.next();
  }

  // 3. 需要登录的前缀，检查会话
  const needsAuth = PROTECTED_PREFIXES.some((prefix) =>
    pathname.startsWith(prefix)
  );

  if (!needsAuth) {
    return NextResponse.next();
  }

  // 4. 向 /api/session/info 查询当前会话
  let isAuthenticated = false;
  try {
    const res = await fetch(
      new URL("/api/session/info", request.url).toString(),
      {
        headers: {
          cookie: request.headers.get("cookie") ?? "",
        },
        cache: "no-store",
      }
    );
    if (res.ok) {
      const json = (await res.json()) as {
        success?: boolean;
        data?: { userId?: string };
      };
      isAuthenticated =
        Boolean(json.success === true) &&
        json.data?.userId !== undefined &&
        json.data.userId !== "anonymous.user";
    }
  } catch {
    // 网络异常时视为未登录
    isAuthenticated = false;
  }

  // 5. 未登录则重定向到登录页，并把原路径带上，登录成功后可跳回
  if (!isAuthenticated) {
    const loginUrl = new URL("/login", request.url);
    loginUrl.searchParams.set("reason", "expired");
    loginUrl.searchParams.set("callback", pathname);
    return NextResponse.redirect(loginUrl);
  }

  return NextResponse.next();
}

export const config = {
  matcher: [
    /*
     * 匹配所有非静态资源路径，避免拦截 _next、favicon 等。
     */
    "/((?!_next/static|_next/image|favicon.ico|.*\\..*$).*)",
  ],
};
