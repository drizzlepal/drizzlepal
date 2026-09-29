"use client";

import { Input } from "@workspace/ui/components/input";

import { Section, type ControlContext } from "./shared";

const ICON_FIELDS = [
  { key: "svg", label: "SVG 图标", placeholder: "/favicon.svg" },
  { key: "ico", label: "ICO 文件", placeholder: "/favicon.ico" },
  { key: "icon32", label: "32px PNG", placeholder: "/favicon-32x32.png" },
  { key: "icon16", label: "16px PNG", placeholder: "/favicon-16x16.png" },
  { key: "iconApple", label: "Apple Touch 180px", placeholder: "/apple-touch-icon.png" },
  { key: "icon192", label: "Android 192px", placeholder: "/android-chrome-192x192.png" },
  { key: "icon512", label: "Android 512px", placeholder: "/android-chrome-512x512.png" },
] as const;

export function BrandingControls({ controls }: { controls: ControlContext }) {
  const branding = readBranding(controls.appearance);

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
      <div className="space-y-2 pt-1">
        <p className="text-xs text-muted-foreground">各尺寸图标 URL（留空使用内置默认）</p>
        {ICON_FIELDS.map(({ key, label, placeholder }) => (
          <div key={key} className="space-y-1">
            <label className="text-[11px] text-muted-foreground/80" htmlFor={`branding-icon-${key}`}>
              {label}
            </label>
            <Input
              id={`branding-icon-${key}`}
              value={typeof branding.icons[key] === "string" ? branding.icons[key] : ""}
              placeholder={placeholder}
              onChange={(event) => updateBranding({ [key]: event.target.value })}
            />
          </div>
        ))}
      </div>
    </Section>
  );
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
