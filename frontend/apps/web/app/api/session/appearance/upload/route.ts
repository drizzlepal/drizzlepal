import { NextRequest, NextResponse } from "next/server";

import { getErrorMessage } from "@workspace/commons/errors";

import { uploadBrandingIcon } from "@/lib/server/branding-assets";
import { getAccessToken } from "@/lib/server/session";

const ALLOWED_TYPES = new Set([
  "image/svg+xml",
  "image/png",
  "image/jpeg",
  "image/webp",
  "image/x-icon",
  "image/vnd.microsoft.icon",
]);
const MAX_UPLOAD_BYTES = 300 * 1024;

/**
 * 品牌图标上传：文件经内容管理域保存为附件（MinIO），返回 `att:<attachmentId>`
 * 引用（写入外观记录）与预签名直链（即时预览）。
 */
export async function POST(request: NextRequest) {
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
  if (!ALLOWED_TYPES.has(file.type)) {
    return NextResponse.json({ message: "仅支持图片文件（svg/png/jpeg/webp/ico）" }, { status: 400 });
  }
  if (file.size > MAX_UPLOAD_BYTES) {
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
