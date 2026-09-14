import { NextResponse } from "next/server";

import { ApiError, getErrorMessage } from "@workspace/commons/errors";
import type { SessionAuthInfo } from "@workspace/domains-auth/domain";

import { serverFetch } from "@/lib/server/fetch";
import { getAccessToken } from "@/lib/server/session";

/**
 * 读取当前登录用户的认证信息（角色/权限/动作级资源码），
 * 供前端做菜单（menu.*）与按钮（button.*）级别权限控制。
 */
export async function GET() {
  const token = await getAccessToken();
  if (!token) {
    return NextResponse.json({ message: "当前未登录" }, { status: 401 });
  }
  try {
    const data = await serverFetch<SessionAuthInfo>("/auth/info", {
      token,
      allowUnauthorized: true,
    });
    return NextResponse.json({ success: true, data });
  } catch (error) {
    const status = error instanceof ApiError && error.status ? error.status : 502;
    return NextResponse.json(
      { message: getErrorMessage(error, "读取用户权限信息失败") },
      { status },
    );
  }
}