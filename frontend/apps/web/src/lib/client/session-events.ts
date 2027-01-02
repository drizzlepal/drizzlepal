/**
 * 客户端会话续期成功事件：任意自动刷新令牌成功（客户端 401 刷新、服务端
 * Route Handler 续期标记等）后广播，AuthProvider 监听并立即重新拉取
 * `/api/session/info`，让菜单按最新权限刷新。
 */
export const SESSION_REFRESHED_EVENT = "drizzlepal:session-refreshed";

/** 服务端 Route Handler 在本次请求内发生过令牌续期时返回的响应头。 */
export const SESSION_REFRESHED_HEADER = "x-drizzlepal-session-refreshed";

export function notifySessionRefreshed() {
  if (typeof window === "undefined") return;
  window.dispatchEvent(new Event(SESSION_REFRESHED_EVENT));
}
