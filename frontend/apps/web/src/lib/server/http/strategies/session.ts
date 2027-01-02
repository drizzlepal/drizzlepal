// 会话策略：登录、刷新、登出、权限信息、外观设置与品牌图标上传。
// 统一由 /api/[...path] 入口分发进入，负责 httpOnly Cookie 读写与后端会话调用。

import { NextRequest, NextResponse } from "next/server";

import { ApiError, getErrorMessage, isAuthError } from "@workspace/commons/errors";
import type { SessionAuthInfo } from "@workspace/domains-auth/domain";
import {
  createBackendSessionApi,
  createSettingsApi,
} from "@workspace/domains-auth/infrastructure";

import { toAppearanceSetting } from "@/lib/models/appearance";
import {
  APPEARANCE_SETTING_KEY,
  fetchEffectiveAppearanceSetting,
  setAppearanceCookie,
  setBrandingCookie,
  syncAppearanceCookie,
} from "@/lib/server/session/appearance-session";
import { resolveBrandingIcons, uploadBrandingIcon } from "@/lib/server/assets/branding-assets";
import { serverFetch } from "@/lib/server/http/fetch";
import {
  ACCESS_TOKEN_COOKIE,
  ANONYMOUS_TOKEN_COOKIE,
  REFRESH_TOKEN_COOKIE,
  accessTokenCookieOptions,
  cookieMaxAgeFrom,
  cookieOptions,
  expiredCookieOptions,
  getAccessToken,
  getAnonymousToken,
  getRefreshToken,
  refreshSessionTokens,
  refreshTokenCookieOptions,
} from "@/lib/server/session/session";

import { AbstractRouteHandler } from "../abstract-route-handler";
import {
  methodNotAllowedResponse,
  notFoundResponse,
  type ApiStrategy,
  type HttpMethod,
  type RequestLogContext,
  type ResolvedRoute,
  type RouteHandler,
} from "./types";

const backendSessionApi = createBackendSessionApi(serverFetch);

/** 匿名访客令牌 Cookie 有效期（后端签发的是 30 分钟访问令牌，这里取 25 分钟提前失效）。 */
const ANONYMOUS_TOKEN_MAX_AGE = 25 * 60;

const ALLOWED_ICON_TYPES = new Set([
  "image/svg+xml",
  "image/png",
  "image/jpeg",
  "image/webp",
  "image/x-icon",
  "image/vnd.microsoft.icon",
]);
const MAX_ICON_UPLOAD_BYTES = 300 * 1024;

interface BackendAnonymousToken {
  userId: string;
  sessionId: string;
  accessToken: string;
  accessTokenExpiresAt?: string;
}

// ---------------------------------------------------------------------------
// 登录
// ---------------------------------------------------------------------------

async function login(request: NextRequest): Promise<Response> {
  const body = (await request.json().catch(() => null)) as {
    identifier?: string;
    password?: string;
    encryptedPassword?: {
      encryptedKey: string;
      iv: string;
      ciphertext: string;
      tag: string;
    };
    deviceType?: string;
    deviceId?: string;
    deviceFingerprint?: string;
  } | null;
  const identifier = body?.identifier ?? "";
  const password = body?.password ?? "";
  const encryptedPassword = body?.encryptedPassword;
  // 优先使用前端传来的浏览器指纹作为设备标识，回退到 deviceId，最后才随机生成
  const deviceFingerprint = body?.deviceFingerprint ?? body?.deviceId ?? crypto.randomUUID();

  try {
    const token = await backendSessionApi.login({
      identifier,
      password,
      encryptedPassword,
      deviceType: body?.deviceType,
      deviceId: deviceFingerprint,
    });

    const response = NextResponse.json({
      userId: token.userId,
      sessionId: token.sessionId,
      username: identifier,
    });
    response.cookies.set(ACCESS_TOKEN_COOKIE, token.accessToken, {
      ...accessTokenCookieOptions,
      maxAge: cookieMaxAgeFrom(token.accessTokenExpiresAt),
    });
    if (token.refreshToken) {
      response.cookies.set(REFRESH_TOKEN_COOKIE, token.refreshToken, {
        ...refreshTokenCookieOptions,
        maxAge: cookieMaxAgeFrom(token.refreshTokenExpiresAt),
      });
    }
    // 浏览器指纹持久化为 Cookie，供后续 serverFetch 带上 X-Device-Fingerprint 头透传至后端日志链路；
    // 同时兼容旧版 drizzlepal_device_id。
    response.cookies.set("drizzlepal_device_fingerprint", String(deviceFingerprint), {
      path: "/",
      httpOnly: true,
      sameSite: "lax",
      maxAge: 60 * 60 * 24 * 365,
    });
    response.cookies.set("drizzlepal_device_id", String(deviceFingerprint), {
      path: "/",
      httpOnly: true,
      sameSite: "lax",
      maxAge: 60 * 60 * 24 * 365,
    });
    await syncAppearanceCookie(response, token.accessToken);
    return response;
  } catch (error) {
    return NextResponse.json(
      { message: getErrorMessage(error, "用户名或密码错误") },
      { status: 401 },
    );
  }
}

// ---------------------------------------------------------------------------
// 刷新
// ---------------------------------------------------------------------------

async function refresh(request: NextRequest): Promise<Response> {
  const refreshToken = request.cookies.get(REFRESH_TOKEN_COOKIE)?.value;
  if (!refreshToken) {
    return NextResponse.json({ message: "未找到刷新令牌" }, { status: 401 });
  }

  try {
    const token = await backendSessionApi.refresh(refreshToken);

    const response = NextResponse.json({ ok: true, accessToken: token.accessToken });
    response.cookies.set(ACCESS_TOKEN_COOKIE, token.accessToken, {
      ...accessTokenCookieOptions,
      maxAge: cookieMaxAgeFrom(token.accessTokenExpiresAt),
    });
    if (token.refreshToken) {
      response.cookies.set(REFRESH_TOKEN_COOKIE, token.refreshToken, {
        ...refreshTokenCookieOptions,
        maxAge: cookieMaxAgeFrom(token.refreshTokenExpiresAt),
      });
    }
    await syncAppearanceCookie(response, token.accessToken);
    return response;
  } catch (error) {
    const response = NextResponse.json(
      { message: getErrorMessage(error, "登录已过期") },
      { status: 401 },
    );
    response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
    response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
    setAppearanceCookie(response, null);
    return response;
  }
}

// ---------------------------------------------------------------------------
// 登出
// ---------------------------------------------------------------------------

async function logout(request: NextRequest): Promise<Response> {
  const accessToken = request.cookies.get(ACCESS_TOKEN_COOKIE)?.value;

  if (accessToken) {
    try {
      await backendSessionApi.logout(accessToken);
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

async function logoutAll(request: NextRequest): Promise<Response> {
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

// ---------------------------------------------------------------------------
// 权限信息（含匿名访客令牌）
// ---------------------------------------------------------------------------

/**
 * 为未登录访问者申领后端签发的匿名访客令牌。
 *
 * 令牌主体固定为 `anonymous.user`，权限不写进令牌，而是每次按「匿名访客」
 * 角色实时解析 —— 因此给该角色增删资源码会立刻对游客生效。
 */
async function issueAnonymousToken(): Promise<string | null> {
  try {
    const issued = await serverFetch<BackendAnonymousToken>("/auth/anonymous", {
      token: "",
      method: "POST",
      allowUnauthorized: true,
    });
    return issued?.accessToken ?? null;
  } catch {
    // 拿不到匿名令牌不阻塞渲染：后续请求会退化为「无令牌」，由后端过滤器兜底
    return null;
  }
}

async function fetchAuthInfo(token: string): Promise<SessionAuthInfo> {
  return serverFetch<SessionAuthInfo>("/auth/info", {
    token,
    allowUnauthorized: true,
  });
}

/**
 * 读取当前访问者的认证信息（角色/权限/动作级资源码）。
 *
 * 登录用户：httpOnly Cookie 中的访问令牌；访问令牌过期时尝试用刷新令牌续期。
 * 会话确已失效：清掉过期登录 Cookie，回落为未登录访客。
 * 未登录访客：自动申领匿名访客令牌并写入 Cookie，返回「匿名访客」角色的资源码，
 * 供前端渲染游客可见的菜单与按钮 —— 与后端鉴权共用同一份资源码。
 */
async function sessionInfo(): Promise<Response> {
  const sessionToken = await getAccessToken();
  let sessionExpired = false;

  if (sessionToken) {
    try {
      const data = await fetchAuthInfo(sessionToken);
      return NextResponse.json({ success: true, data });
    } catch (error) {
      if (!isAuthError(error)) {
        const status = error instanceof ApiError && error.status ? error.status : 502;
        return NextResponse.json(
          { message: getErrorMessage(error, "读取用户权限信息失败") },
          { status },
        );
      }
      sessionExpired = true;
    }
  }

  // 访问令牌 Cookie 到期后会被浏览器直接删除，此时仅剩刷新令牌；
  // 访问令牌缺失或失效都应先尝试续期，避免把已登录用户误判成匿名访客。
  const refreshToken = await getRefreshToken();
  if (refreshToken) {
    try {
      const token = await refreshSessionTokens(refreshToken, (value) =>
        backendSessionApi.refresh(value),
      );
      if (token) {
        const data = await fetchAuthInfo(token.accessToken);
        const response = NextResponse.json({ success: true, data });
        response.cookies.set(ACCESS_TOKEN_COOKIE, token.accessToken, {
          ...accessTokenCookieOptions,
          maxAge: cookieMaxAgeFrom(token.accessTokenExpiresAt),
        });
        if (token.refreshToken) {
          response.cookies.set(REFRESH_TOKEN_COOKIE, token.refreshToken, {
            ...refreshTokenCookieOptions,
            maxAge: cookieMaxAgeFrom(token.refreshTokenExpiresAt),
          });
        }
        await syncAppearanceCookie(response, token.accessToken);
        return response;
      }
    } catch {
      // 刷新失败说明会话确已失效，继续走匿名访客兜底
    }
    // 刷新令牌已存在但续期失败，需清理残留登录 Cookie
    sessionExpired = true;
  }

  try {
    const existingAnonymousToken = await getAnonymousToken();
    let anonymousToken = existingAnonymousToken ?? (await issueAnonymousToken());
    let data: SessionAuthInfo;
    try {
      data = await fetchAuthInfo(anonymousToken ?? "");
    } catch (error) {
      // 匿名令牌可能已过期：重新申领一次再取权限
      if (existingAnonymousToken && isAuthError(error)) {
        anonymousToken = await issueAnonymousToken();
        data = await fetchAuthInfo(anonymousToken ?? "");
      } else {
        throw error;
      }
    }

    const response = NextResponse.json({ success: true, data });
    if (sessionExpired) {
      response.cookies.set(ACCESS_TOKEN_COOKIE, "", expiredCookieOptions);
      response.cookies.set(REFRESH_TOKEN_COOKIE, "", expiredCookieOptions);
      setAppearanceCookie(response, null);
    }
    if (!existingAnonymousToken && anonymousToken) {
      response.cookies.set(ANONYMOUS_TOKEN_COOKIE, anonymousToken, {
        ...cookieOptions,
        maxAge: ANONYMOUS_TOKEN_MAX_AGE,
      });
    }
    return response;
  } catch (error) {
    const status = error instanceof ApiError && error.status ? error.status : 502;
    return NextResponse.json(
      { message: getErrorMessage(error, "读取用户权限信息失败") },
      { status },
    );
  }
}

// ---------------------------------------------------------------------------
// 外观设置
// ---------------------------------------------------------------------------

/**
 * 读取当前生效外观（系统 + 用户合并）。登录后 SPA 不会重跑 SSR 读 cookie，
 * 客户端用该接口主动拉取并应用，避免登录后要手动刷新。
 */
async function getAppearance(): Promise<Response> {
  const token = await getAccessToken();
  if (!token) {
    return NextResponse.json({ message: "当前未登录" }, { status: 401 });
  }
  try {
    const setting = await fetchEffectiveAppearanceSetting(token);
    // 上传图标存的是 att:<attachmentId> 引用，对客户端要换成预签名直链才能直接用
    const branding = (setting as { branding?: { icons?: Record<string, string> } } | null)?.branding;
    const data =
      branding?.icons && Object.values(branding.icons).some((v) => v.startsWith("att:"))
        ? { ...setting, branding: { ...branding, icons: await resolveBrandingIcons(branding.icons) } }
        : setting;
    // cookie 存未解析的 att: 引用（短），SSR 侧凭 token 实时换直链
    const response = NextResponse.json({ success: true, data });
    setBrandingCookie(response, toAppearanceSetting(setting));
    return response;
  } catch (error) {
    return NextResponse.json(
      { message: getErrorMessage(error, "读取外观设置失败") },
      { status: 502 },
    );
  }
}

/**
 * 保存当前用户的外观设置：
 * 1. 写入后端用户级设置（ui.appearance），重新登录后仍可恢复；
 * 2. 同步更新 drizzlepal_appearance cookie，刷新页面（SSR）立即生效，无需重新登录。
 * body 为 null 时表示重置（cookie 置空，回到默认外观）。
 */
async function updateAppearance(request: NextRequest): Promise<Response> {
  const token = await getAccessToken();
  if (!token) {
    return NextResponse.json({ message: "当前未登录" }, { status: 401 });
  }

  const body = await request.json().catch(() => null);
  const setting = toAppearanceSetting(body);

  const settingsApi = createSettingsApi((path, options) =>
    serverFetch(path, { ...options, token }),
  );
  try {
    await settingsApi.updateCurrentUserSetting(APPEARANCE_SETTING_KEY, setting);
  } catch (error) {
    return NextResponse.json(
      { message: getErrorMessage(error, "保存外观设置失败") },
      { status: 502 },
    );
  }

  const response = NextResponse.json({ success: true, data: setting });
  setBrandingCookie(response, setting);
  return response;
}

/**
 * 品牌图标上传：文件经内容管理域保存为附件（MinIO），返回 `att:<attachmentId>`
 * 引用（写入外观记录）与预签名直链（即时预览）。
 */
async function uploadAppearanceIcon(request: NextRequest): Promise<Response> {
  const token = await getAccessToken();
  if (!token) {
    return NextResponse.json({ message: "当前未登录" }, { status: 401 });
  }

  let form: FormData;
  try {
    form = await request.formData();
  } catch {
    return NextResponse.json({ message: "请求体不是有效的表单" }, { status: 400 });
  }
  const key = String(form.get("key") ?? "");
  const file = form.get("file");
  if (!key || !(file instanceof File)) {
    return NextResponse.json({ message: "缺少 key 或 file" }, { status: 400 });
  }
  if (!ALLOWED_ICON_TYPES.has(file.type)) {
    return NextResponse.json({ message: "仅支持图片文件（svg/png/jpeg/webp/ico）" }, { status: 400 });
  }
  if (file.size > MAX_ICON_UPLOAD_BYTES) {
    return NextResponse.json({ message: "图片过大（上限 300KB）" }, { status: 400 });
  }

  try {
    const result = await uploadBrandingIcon(key, file);
    return NextResponse.json({ success: true, key, attachmentId: result.attachmentId, url: result.url });
  } catch (error) {
    return NextResponse.json(
      { message: getErrorMessage(error, "图标上传失败") },
      { status: 502 },
    );
  }
}

// ---------------------------------------------------------------------------
// 策略路由表
// ---------------------------------------------------------------------------

const SESSION_ROUTES: Record<string, Partial<Record<HttpMethod, RouteHandler>>> = {
  "/api/session/login": { POST: login },
  "/api/session/refresh": { POST: refresh },
  "/api/session/logout": { POST: logout },
  "/api/session/logout-all": { POST: logoutAll },
  "/api/session/info": { GET: sessionInfo },
  "/api/session/appearance": { GET: getAppearance, PUT: updateAppearance },
  "/api/session/appearance/upload": { POST: uploadAppearanceIcon },
};

export class SessionStrategy extends AbstractRouteHandler implements ApiStrategy {
  readonly reservedPrefixes = ["/api/session"];

  constructor() {
    super("session");
  }

  resolve(pathname: string): ResolvedRoute | null {
    const handlers = SESSION_ROUTES[pathname];
    if (!handlers) return null;
    return { methods: Object.keys(handlers) as HttpMethod[] };
  }

  protected async handleRequest(
    request: NextRequest,
    context: RequestLogContext,
  ): Promise<Response> {
    context.scope = this.scope;
    const pathname = new URL(request.url).pathname;
    const method = request.method.toUpperCase() as HttpMethod;
    const handlers = SESSION_ROUTES[pathname];
    if (!handlers) return notFoundResponse();
    const handler = handlers[method];
    if (!handler) return methodNotAllowedResponse(Object.keys(handlers));
    return handler(request);
  }
}

export const sessionStrategy = new SessionStrategy();
