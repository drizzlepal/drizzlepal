// Profile API - 个人中心（当前登录用户自助资料/安全/会话管理）。
// 绑定后端 auth 域 ProfileInfraController（/api/auth/me）的 HTTP 契约到 Next.js
// Server Action 传输层（serverFetch），统一经错误处理中间件转发。

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/profile-api")>("profile");

export const fetchProfile = api.fetchProfile;
export const updateProfile = api.updateProfile;
export const changePassword = api.changePassword;
export const fetchSessions = api.fetchSessions;
export const revokeSession = api.revokeSession;
export const uploadAvatar = api.uploadAvatar;

export type {
  ProfileDTO,
  SessionDTO,
  UpdateProfileCmd,
} from "../../server/api/domains/profile-api";
