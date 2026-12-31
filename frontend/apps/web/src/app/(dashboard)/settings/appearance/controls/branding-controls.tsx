"use client";

import * as React from "react";
import { ImageUp, Loader2, RotateCcw } from "lucide-react";

import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";

import { Section, type ControlContext } from "./shared";
import { resolveBranding } from "@/lib/models/appearance";

const ICON_FIELDS = [
  { key: "svg", label: "SVG 图标", placeholder: "/favicon.svg", target: 0, accept: "image/svg+xml" },
  { key: "ico", label: "ICO 文件", placeholder: "/favicon.ico", target: 0, accept: "image/x-icon,image/vnd.microsoft.icon" },
  { key: "icon32", label: "32px PNG", placeholder: "/favicon-32x32.png", target: 32, accept: "image/png,image/jpeg,image/webp" },
  { key: "icon16", label: "16px PNG", placeholder: "/favicon-16x16.png", target: 16, accept: "image/png,image/jpeg,image/webp" },
  { key: "iconApple", label: "Apple Touch 180px", placeholder: "/apple-touch-icon.png", target: 180, accept: "image/png,image/jpeg,image/webp" },
  { key: "icon192", label: "Android 192px", placeholder: "/android-chrome-192x192.png", target: 192, accept: "image/png,image/jpeg,image/webp" },
  { key: "icon512", label: "Android 512px", placeholder: "/android-chrome-512x512.png", target: 512, accept: "image/png,image/jpeg,image/webp" },
] as const;

const MAX_UPLOAD_BYTES = 300 * 1024;

export function BrandingControls({ controls }: { controls: ControlContext }) {
  const branding = readBranding(controls.appearance);
  const resolved = resolveBranding(controls.appearance);
  const [uploadingKey, setUploadingKey] = React.useState<string | null>(null);
  const [previews, setPreviews] = React.useState<Record<string, string>>({});

  const updateBranding = (patch: Partial<Record<string, string>>) => {
    controls.update((current) => {
      const existing = isRecord(current.branding) ? current.branding : {};
      const existingIcons = isRecord(existing.icons) ? existing.icons : {};
      const icons = { ...existingIcons };
      for (const [key, value] of Object.entries(patch)) {
        if (key === "title") continue;
        if (value === "") delete icons[key];
        else icons[key] = value;
      }
      const next: Record<string, unknown> = { ...existing, icons };
      if ("title" in patch) {
        if (patch.title === "") delete next.title;
        else next.title = patch.title;
      }
      return { ...current, branding: next };
    });
  };

  const handleUpload = async (key: string, target: number, file: File | undefined) => {
    if (!file) return;
    if (!file.type.startsWith("image/")) {
      alert("仅支持图片文件（svg/png/jpeg/webp/ico）");
      return;
    }
    if (file.size > MAX_UPLOAD_BYTES) {
      alert("图片过大（上限 300KB），请压缩后再上传");
      return;
    }
    setUploadingKey(key);
    try {
      const payload = await normalizeIconFile(file, target);
      const form = new FormData();
      form.append("key", key);
      form.append("file", payload);
      const resp = await fetch("/api/session/appearance/upload", { method: "POST", body: form });
      const body = await resp.json().catch(() => null);
      if (!resp.ok || !body?.attachmentId) {
        alert(body?.message ?? "图标上传失败");
        return;
      }
      setPreviews((prev) => ({ ...prev, [key]: body.url as string }));
      updateBranding({ [key]: `att:${body.attachmentId as string}` });
    } catch {
      alert("图标上传失败，请稍后重试");
    } finally {
      setUploadingKey(null);
    }
  };

  return (
    <Section title="品牌与标题" hint="空值回落默认">
      <div className="space-y-2">
        <label className="text-xs text-muted-foreground" htmlFor="branding-title">
          网页标题
        </label>
        <Input
          id="branding-title"
          value={branding.title}
          placeholder="Drizzlepal"
          onChange={(event) => updateBranding({ title: event.target.value })}
        />
      </div>

      {/* 标签页效果预览：图标 + 标题 */}
      <div className="mt-2 flex items-center gap-2 rounded-md border border-border/60 bg-muted/30 px-2 py-1.5">
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img
          src={resolved.icons.icon32}
          alt=""
          width={16}
          height={16}
          className="size-4 shrink-0 object-contain"
        />
        <span className="truncate text-xs text-muted-foreground">{resolved.title}</span>
      </div>

      <div className="space-y-2.5 pt-2">
        <p className="text-xs text-muted-foreground">各尺寸图标（可上传或填 URL，留空回落默认）</p>
        {ICON_FIELDS.map(({ key, label, placeholder, target, accept }) => {
          const inputId = `branding-icon-${key}`;
          const current = branding.icons[key] ?? "";
          return (
            <div key={key} className="space-y-1">
              <div className="flex items-center justify-between gap-2">
                <label className="text-[11px] text-muted-foreground/80" htmlFor={inputId}>
                  {label}
                </label>
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img
                  src={previews[key] ?? resolved.icons[key as keyof typeof resolved.icons]}
                  alt={`${label} 预览`}
                  width={24}
                  height={24}
                  className="size-6 rounded border border-border/60 bg-background object-contain p-0.5"
                />
              </div>
              <div className="flex items-center gap-1.5">
                <Input
                  id={inputId}
                  value={previews[key] ?? current}
                  placeholder={placeholder}
                  onChange={(event) => {
                    const value = event.target.value;
                    setPreviews((prev) => {
                      const next = { ...prev };
                      if (next[key] === value) delete next[key];
                      return next;
                    });
                    updateBranding({ [key]: value });
                  }}
                  className="h-7 min-w-0 flex-1 text-xs"
                />
                <label
                  htmlFor={`${inputId}-upload`}
                  className="inline-flex h-7 shrink-0 cursor-pointer items-center gap-1 rounded-md border border-border bg-background px-2 text-xs text-muted-foreground hover:bg-muted/60"
                >
                  {uploadingKey === key ? (
                    <Loader2 className="size-3.5 animate-spin" />
                  ) : (
                    <ImageUp className="size-3.5" />
                  )}
                  {uploadingKey === key ? "上传中" : "上传"}
                </label>
                <input
                  id={`${inputId}-upload`}
                  type="file"
                  accept={accept}
                  disabled={uploadingKey === key}
                  className="hidden"
                  onChange={(event) => {
                    void handleUpload(key, target, event.target.files?.[0]);
                    event.target.value = "";
                  }}
                />
                {current !== "" ? (
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    aria-label={`清除 ${label}`}
                    className="size-7 shrink-0"
                    onClick={() => updateBranding({ [key]: "" })}
                  >
                    <RotateCcw className="size-3.5" />
                  </Button>
                ) : null}
              </div>
            </div>
          );
        })}
      </div>
    </Section>
  );
}

/** 位图按 target 规格化为正方形 PNG 文件（等比 contain 居中）；svg/ico 原样上传。 */
async function normalizeIconFile(file: File, target: number): Promise<File> {
  if (target === 0 || file.type === "image/svg+xml" || file.type.includes("icon")) return file;
  try {
    const bitmap = await createImageBitmap(file);
    const canvas = document.createElement("canvas");
    canvas.width = target;
    canvas.height = target;
    const ctx = canvas.getContext("2d");
    if (!ctx) return file;
    const k = Math.min(target / bitmap.width, target / bitmap.height);
    const dw = Math.round(bitmap.width * k);
    const dh = Math.round(bitmap.height * k);
    ctx.imageSmoothingEnabled = true;
    ctx.imageSmoothingQuality = "high";
    ctx.drawImage(bitmap, (target - dw) / 2, (target - dh) / 2, dw, dh);
    bitmap.close();
    const blob = await new Promise<Blob | null>((r) => canvas.toBlob(r, "image/png"));
    if (!blob) return file;
    const name = `${file.name.replace(/\.[^.]+$/, "")}-${target}.png`;
    return new File([blob], name, { type: "image/png" });
  } catch {
    return file;
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function readBranding(setting: Record<string, unknown>): { title: string; icons: Record<string, string> } {
  const node = isRecord(setting.branding) ? setting.branding : {};
  const icons = isRecord(node.icons) ? node.icons : {};
  const strings: Record<string, string> = {};
  for (const [key, value] of Object.entries(icons)) if (typeof value === "string") strings[key] = value;
  return { title: typeof node.title === "string" ? node.title : "", icons: strings };
}


