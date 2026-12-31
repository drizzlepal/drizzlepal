// 品牌图标的持久化：经内容管理（content 域）把图标保存为附件文件（MinIO），
// 外观记录里只存 `att:<attachmentId>` 引用；渲染时实时换预签名直链（1 小时有效，
// 每次服务端渲染重新签名，匿名访客也可直接访问签名 URL）。

import {
  createContent,
  fetchContentAttachmentUrl,
  uploadContentAttachment,
} from "../api/domains/content-api";
import { fetchSystemSetting, updateSystemSetting } from "../api/domains/settings-api";


// 预签名直链内存缓存：后端签名有效期 1 小时，这里 30 分钟后强制重签
const resolvedCache = new Map<string, { url: string; expiresAt: number }>();
const CACHE_TTL_MS = 30 * 60 * 1000;

export interface BrandingIconUpload {
  attachmentId: string;
  url: string;
}

/** 品牌图标所属的专用内容实体 id：首次使用时自动创建，登记到系统级 ui.appearance。 */
export async function ensureAssetsContentId(): Promise<string> {
  const setting = await fetchSystemSetting("ui.appearance").catch(() => null);
  const value = setting?.value;
  const existing =
    value && typeof value === "object" && !Array.isArray(value)
      ? (value as Record<string, unknown>)
      : {};
  const branding = typeof existing.branding === "object" && existing.branding !== null
    ? (existing.branding as Record<string, unknown>)
    : {};
  if (typeof branding.assetsContentId === "string" && branding.assetsContentId !== "") {
    return branding.assetsContentId;
  }

  const created = await createContent({
    type: "MULTIMEDIA",
    title: "站点品牌图标",
    summary: "外观设置上传的站点图标（favicon 等），由系统自动维护",
    visibility: "PRIVATE",
  });
  const contentId = created.id;
  await updateSystemSetting("ui.appearance", {
    ...existing,
    branding: { ...branding, assetsContentId: contentId },
  });
  return contentId;
}

/** 上传一个品牌图标文件到内容管理，返回附件引用与预签名预览直链。 */
export async function uploadBrandingIcon(key: string, file: File): Promise<BrandingIconUpload> {
  const contentId = await ensureAssetsContentId();
  const attachment = await uploadContentAttachment(contentId, file);
  const attachmentId = attachment.id;
  const withUrl = await fetchContentAttachmentUrl(contentId, attachmentId);
  const url = withUrl.url;
  resolvedCache.set(cacheKey(attachmentId), { url, expiresAt: Date.now() + CACHE_TTL_MS });
  void key;
  return { attachmentId, url };
}

/** `att:<attachmentId>` → 预签名直链（带缓存）；非引用原样返回 null。 */
export async function resolveAttachmentRef(
  ref: string | undefined,
): Promise<string | null> {
  if (typeof ref !== "string" || !ref.startsWith("att:")) return null;
  const attachmentId = ref.slice(4);
  const cached = resolvedCache.get(cacheKey(attachmentId));
  if (cached && cached.expiresAt > Date.now()) return cached.url;
  try {
    const contentId = await ensureAssetsContentId();
    const withUrl = await fetchContentAttachmentUrl(contentId, attachmentId);
    const url = withUrl.url;
    resolvedCache.set(cacheKey(attachmentId), { url, expiresAt: Date.now() + CACHE_TTL_MS });
    return url;
  } catch {
    return null;
  }
}

/** 批量解析 branding.icons 中的 `att:` 引用，返回可直接用于 <link>/<img> 的图标表。 */
export async function resolveBrandingIcons(
  icons: Record<string, string>,
): Promise<Record<string, string>> {
  const resolved: Record<string, string> = {};
  for (const [key, value] of Object.entries(icons)) {
    if (typeof value !== "string" || value === "") continue;
    if (value.startsWith("att:")) {
      const url = await resolveAttachmentRef(value);
      if (url) resolved[key] = url;
    } else {
      resolved[key] = value;
    }
  }
  return resolved;
}

function cacheKey(attachmentId: string): string {
  return attachmentId;
}
