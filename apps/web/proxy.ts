import { NextResponse, type NextRequest } from "next/server";

// Keep in sync with ACCESS_TOKEN_COOKIE in lib/server/session.ts.
// Importing that module here would pull in next/headers (unavailable on the edge),
// so the cookie name is duplicated intentionally.
const ACCESS_TOKEN_COOKIE = "drizzlepal_access_token";

const PROTECTED_PREFIXES = ["/auth", "/contents", "/schedules", "/settings", "/tags", "/task-center"];

export function proxy(req: NextRequest) {
  const { pathname } = req.nextUrl;
  const isProtected = PROTECTED_PREFIXES.some(
    (prefix) => pathname === prefix || pathname.startsWith(prefix + "/"),
  );
  if (!isProtected) {
    return NextResponse.next();
  }

  const token = req.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
  if (!token) {
    const url = req.nextUrl.clone();
    url.pathname = "/";
    return NextResponse.redirect(url);
  }

  return NextResponse.next();
}

export const config = {
  matcher: [
    "/auth/:path*",
    "/contents/:path*",
    "/schedules/:path*",
    "/settings/:path*",
    "/tags/:path*",
    "/task-center/:path*",
  ],
};
