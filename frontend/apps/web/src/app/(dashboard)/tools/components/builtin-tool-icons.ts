// 内置工具的默认图标映射：按 tool.code 关联 lucide 图标。
// 渲染优先级：管理员上传的 `att:` 自定义图标 > 此内置映射 > 默认扳手。
// 内置工具种子数据里的 icon 从来都是无效占位（tool-0003 已置 NULL），
// 因此前端按 code 内置一组图标，开箱即有语义化展示。

import type { LucideIcon } from "lucide-react";
import {
  Ampersand,
  Binary,
  Database,
  FileCode2,
  FileJson2,
  Fingerprint,
  FolderSearch,
  Hash,
  Image,
  KeyRound,
  Languages,
  Link2,
  Lock,
  LockKeyhole,
  Palette,
  ScanFace,
  ShieldCheck,
} from "lucide-react";

export const BUILTIN_TOOL_ICONS: Record<string, LucideIcon> = {
  // 编码
  base64: Binary,
  url: Link2,
  hex: Hash,
  "html-entity": Ampersand,
  "unicode-escape": Languages,
  // 加解密
  aes: Lock,
  des: LockKeyhole,
  rsa: KeyRound,
  hash: Fingerprint,
  hmac: ShieldCheck,
  // 格式化
  "json-format": FileJson2,
  "xml-format": FileCode2,
  "sql-format": Database,
  // 其他
  "color-convert": Palette,
  "path-search": FolderSearch,
  "image-process": Image,
  "id-photo": ScanFace,
};
