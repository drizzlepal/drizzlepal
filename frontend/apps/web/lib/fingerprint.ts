// 浏览器指纹（Browser Fingerprinting）
// 使用 @fingerprintjs/fingerprintjs@3（MIT 开源）生成访客设备指纹，
// 作为登录时的设备标识（deviceId）发给后端，并写入 httpOnly Cookie，
// 实现服务端会话绑定：同一设备/指纹的登录会话可被后端识别与审计。

import FingerprintJS from "@fingerprintjs/fingerprintjs";

let fpPromise: Promise<string> | null = null;

/**
 * 获取浏览器指纹（访客标识）。
 * 首次调用会初始化 FingerprintJS agent，后续复用同一实例。
 * 仅在浏览器客户端调用；服务端 SSR 时返回空字符串。
 */
export async function getDeviceFingerprint(): Promise<string> {
  if (typeof window === "undefined") {
    return "";
  }

  if (!fpPromise) {
    fpPromise = FingerprintJS.load().then((fp) => fp.get()).then((result) => result.visitorId);
  }

  return fpPromise;
}

/**
 * 获取或创建持久化设备 ID（回退方案，当指纹不可用时使用）。
 * 优先复用 localStorage 中的 drizzlepal_device_id，不存在则随机生成。
 */
export function getOrCreateFallbackDeviceId(): string {
  if (typeof window === "undefined") {
    return "";
  }
  const KEY = "drizzlepal_device_id";
  let deviceId = window.localStorage.getItem(KEY);
  if (!deviceId) {
    deviceId = window.crypto?.randomUUID?.() ?? Math.random().toString(36).slice(2);
    try {
      window.localStorage.setItem(KEY, deviceId);
    } catch {
      // localStorage 不可用时忽略
    }
  }
  return deviceId;
}
