import { NextRequest, NextResponse } from "next/server";

import { createBackendSessionApi } from "@workspace/domains-auth/infrastructure";

import { serverFetch } from "@/lib/server/fetch";
import {
  ACCESS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  expiredCookieOptions,
} from "@/lib/server/session";
import { setAppearanceCookie } from "@/lib/server/appearance-session";

const backendSessionApi = createBackendSessionApi(serverFetch);

export async function POST(request: NextRequest) {
  const accessToken = request.cookies.get(ACCESS_TOKEN_COOKIE)?.value;

  if (accessToken) {
    try {
      await backendSessionApi.logoutAll(accessToken);
    } catch {
      // ignore backend logout failures - local session is cleared regardless
    }
  }

  const response = NextResponse.json({ ok: true });
  response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
  response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
  setAppearanceCookie(response, null);
  return response;
}
