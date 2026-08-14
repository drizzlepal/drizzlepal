import { NextRequest, NextResponse } from "next/server";
import { serverFetch } from "@/lib/server/fetch";
import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  expiredCookieOptions,
} from "@/lib/server/session";

export async function POST(request: NextRequest) {
  const accessToken = request.cookies.get(ACCESS_TOKEN_COOKIE)?.value;

  if (accessToken) {
    try {
      await serverFetch("/api/auth/logout", {
        method: "POST",
        token: accessToken,
        allowUnauthorized: true,
      });
    } catch {
      // ignore backend logout failures - local session is cleared regardless
    }
  }

  const response = NextResponse.json({ ok: true });
  response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
  response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
  return response;
}
