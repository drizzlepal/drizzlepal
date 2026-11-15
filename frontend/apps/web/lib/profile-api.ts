// Profile API - 个人中心（当前登录用户自助资料/安全/会话管理）。
// 绑定后端 auth 域 ProfileInfraController（/api/auth/me）的 HTTP 契约到 Next.js
// Server Action 传输层（serverFetch）。错误沿 isAuthError() 链路由客户端识别。

"use server";

import { serverFetch } from "./server/fetch";

// ============ Types aligned with ProfileInfraController ============

export interface ProfileDTO {
  userId: string;
  /** 用户名（登录标识，不可修改）。 */
  username: string;
  nickname?: string | null;
  email?: string | null;
  mobile?: string | null;
  avatarUrl?: string | null;
  bio?: string | null;
  createdAt?: string | null;
}

export interface UpdateProfileCmd {
  nickname?: string | null;
  email?: string | null;
  mobile?: string | null;
  bio?: string | null;
}

export interface SessionDTO {
  sessionId: string;
  deviceType?: string | null;
  deviceId?: string | null;
  clientIp?: string | null;
  userAgent?: string | null;
  /** 是否当前登录会话。 */
  current: boolean;
  issuedAt?: string | null;
  lastAccessAt?: string | null;
  expiresAt?: string | null;
}

// ============ Server actions ============

/** 查询个人资料（GET /api/auth/me）。 */
export async function fetchProfile(): Promise<ProfileDTO> {
  return serverFetch<ProfileDTO>(`/auth/me`);
}

/** 更新个人资料（PUT /api/auth/me）。 */
export async function updateProfile(cmd: UpdateProfileCmd): Promise<ProfileDTO> {
  return serverFetch<ProfileDTO>(`/auth/me`, {
    method: "PUT",
    body: JSON.stringify(cmd),
  });
}

/** 修改密码（PUT /api/auth/me/password）。成功后其他设备会话被吊销。 */
export async function changePassword(oldPassword: string, newPassword: string): Promise<void> {
  await serverFetch<null>(`/auth/me/password`, {
    method: "PUT",
    body: JSON.stringify({ oldPassword, newPassword }),
  });
}

/** 查询活跃会话列表（GET /api/auth/me/sessions）。 */
export async function fetchSessions(): Promise<SessionDTO[]> {
  return serverFetch<SessionDTO[]>(`/auth/me/sessions`);
}

/** 吊销指定会话/踢出其他设备（DELETE /api/auth/me/sessions/:sessionId）。 */
export async function revokeSession(sessionId: string): Promise<void> {
  await serverFetch<null>(`/auth/me/sessions/${sessionId}`, { method: "DELETE" });
}

/** 上传头像（PUT /api/auth/me/avatar，multipart）。返回更新后的资料。 */
export async function uploadAvatar(file: File): Promise<ProfileDTO> {
  const form = new FormData();
  form.append("file", file, file.name);
  return serverFetch<ProfileDTO>(`/auth/me/avatar`, { method: "PUT", body: form });
}
