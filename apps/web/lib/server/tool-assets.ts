// 工具图标的持久化：经内容管理（content 域）把图标保存为附件文件（MinIO），
// 工具记录里只存 `att:<attachmentId>` 引用；渲染时实时换预签名直链（1 小时有效，
// 每次服务端渲染重新签名，匿名访客也可直接访问签名 URL）。
//
// 与 branding-assets 同构，但使用独立的系统设置键 `ui.tools` 与独立内容实体，
// 避免与站点品牌图标互相覆盖。

import {
  createContent,
  fetchContentAttachmentUrl,
  uploadContentAttachment,
} from "@/lib/content-api";
import { fetchSystemSetting, updateSystemSetting } from "@/lib/settings-api";

// 预签名直链内存缓存：后端签名有效期 1 小时，这里 30 分钟后强制重签
const resolvedCache = new Map<string, { url: string; expiresAt: number }>();
// 解析失败（附件被删/引用失效）也短缓存 5 分钟，避免每次渲染都白打一次附件查询
const failedCache = new Map<string, number>();
const CACHE_TTL_MS = 30 * 60 * 1000;
const FAILED_TTL_MS = 5 * 60 * 1000;

export interface ToolIconUpload {
  attachmentId: string;
  url: string;
}

/** 工具图标所属的专用内容实体 id：首次使用时自动创建，登记到系统级 ui.tools。 */
export async function ensureToolsContentId(): Promise<string> {
  const setting = await fetchSystemSetting("ui.tools").catch(() => null);
  const value = setting?.value;
  const existing =
    value && typeof value === "object" && !Array.isArray(value)
      ? (value as Record<string, unknown>)
      : {};
  if (typeof existing.assetsContentId === "string" && existing.assetsContentId !== "") {
    return existing.assetsContentId;
  }

  const created = await createContent({
    type: "MULTIMEDIA",
    title: "工具图标",
    summary: "工具管理上传的工具图标，由系统自动维护",
    visibility: "PRIVATE",
  });
  const contentId = created.id;
  await updateSystemSetting("ui.tools", {
    ...existing,
    assetsContentId: contentId,
  });
  return contentId;
}

/** 上传一个工具图标文件到内容管理，返回附件引用与预签名预览直链。 */
export async function uploadToolIcon(file: File): Promise<ToolIconUpload> {
  const contentId = await ensureToolsContentId();
  const attachment = await uploadContentAttachment(contentId, file);
  const attachmentId = attachment.id;
  const withUrl = await fetchContentAttachmentUrl(contentId, attachmentId);
  const url = withUrl.url;
  resolvedCache.set(cacheKey(attachmentId), { url, expiresAt: Date.now() + CACHE_TTL_MS });
  return { attachmentId, url };
}

/** `att:<attachmentId>` → 预签名直链（带缓存）；非引用返回 null。 */
export async function resolveToolIconRef(
  ref: string | undefined | null,
): Promise<string | null> {
  if (typeof ref !== "string" || !ref.startsWith("att:")) return null;
  const attachmentId = ref.slice(4);
  const key = cacheKey(attachmentId);
  const cached = resolvedCache.get(key);
  if (cached && cached.expiresAt > Date.now()) return cached.url;
  const failedAt = failedCache.get(key);
  if (failedAt !== undefined && Date.now() - failedAt < FAILED_TTL_MS) return null;
  try {
    const contentId = await ensureToolsContentId();
    const withUrl = await fetchContentAttachmentUrl(contentId, attachmentId);
    const url = withUrl.url;
    failedCache.delete(key);
    resolvedCache.set(key, { url, expiresAt: Date.now() + CACHE_TTL_MS });
    return url;
  } catch {
    failedCache.set(key, Date.now());
    return null;
  }
}

function cacheKey(attachmentId: string): string {
  return `tool-icon:${attachmentId}`;
}
