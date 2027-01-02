// 请求级会话续期标记：Route Handler 通过 AsyncLocalStorage 包裹请求处理，
// serverFetch 在其内部完成令牌续期时打标记，最终由 AbstractRouteHandler
// 把标记写入响应头，通知浏览器端刷新菜单。

import { AsyncLocalStorage } from "node:async_hooks";

export interface SessionRefreshState {
  refreshed: boolean;
}

const storage = new AsyncLocalStorage<SessionRefreshState>();

export function runWithSessionRefreshState<T>(
  state: SessionRefreshState,
  fn: () => Promise<T>,
): Promise<T> {
  return storage.run(state, fn);
}

export function markSessionRefreshed(): void {
  const state = storage.getStore();
  if (state) {
    state.refreshed = true;
  }
}
