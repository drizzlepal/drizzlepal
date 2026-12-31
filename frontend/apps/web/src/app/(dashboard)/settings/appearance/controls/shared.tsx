"use client";

import * as React from "react";

import { ColorPicker } from "@workspace/ui/components/color-picker";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";

import {
  isRecord,
  modeColorValue,
  modeSetToken,
  modeTokenSet,
  readThemeToken,
  type AppearanceSetting,
  type ModeSetName,
  type ThemeMode,
} from "@/lib/models/appearance";

export interface ControlContext {
  themeMode: ThemeMode;
  pref: ModeSetName;
  appearance: AppearanceSetting;
  update: (updater: (current: AppearanceSetting) => AppearanceSetting) => void;
}

export function useMounted(): boolean {
  const [mounted, setMounted] = React.useState(false);
  React.useEffect(() => {
    setMounted(true);
  }, []);
  return mounted;
}

export function ensureAppearance(setting: AppearanceSetting | null): AppearanceSetting {
  if (setting) return { ...setting };
  return {
    defaultTheme: "dark",
    enableSystemTheme: false,
    radius: "1rem",
    zoom: 1,
    tokens: { modes: {} },
  };
}

/**
 * Immutably set a (possibly nested) token inside a named token group.
 * @example setGroupPath(update, "base", ["sidebar", "background"], color)
 */
export function setGroupPath(
  update: ControlContext["update"],
  groupName: string,
  path: string[],
  value: unknown,
) {
  setGroupPaths(update, [{ group: groupName, path, value }]);
}

/**
 * Atomically write several (possibly nested) tokens in a single state update.
 * This keeps sibling writes consistent: without it, a second write in the same
 * handler is computed against the pre-update appearance and clobbers the first.
 */
export function setGroupPaths(
  update: ControlContext["update"],
  entries: { group: string; path: string[]; value: unknown }[],
) {
  update((current) => {
    const tokens = isRecord(current.tokens) ? { ...current.tokens } : {};
    for (const { group, path, value } of entries) {
      const root: Record<string, unknown> = isRecord(tokens[group])
        ? { ...tokens[group] }
        : {};
      tokens[group] = root;
      let node = root;
      for (let i = 0; i < path.length - 1; i++) {
        const segment = path[i]!;
        const next = isRecord(node[segment]) ? { ...node[segment] } : {};
        node[segment] = next;
        node = next;
      }
      node[path[path.length - 1]!] = value;
    }
    return { ...current, tokens };
  });
}

export function resolveRenderedColor(variableName: string, fallback: string): string {
  if (typeof document === "undefined") return fallback;
  const el = document.createElement("span");
  el.style.color = `var(${variableName})`;
  el.style.position = "absolute";
  el.style.opacity = "0";
  el.style.pointerEvents = "none";
  document.body.appendChild(el);
  const resolved = getComputedStyle(el).color;
  el.remove();
  if (resolved.startsWith("rgb(")) {
    return resolved.replace("rgb(", "rgba(").replace(")", ", 1)");
  }
  if (resolved.startsWith("rgba(")) {
    return resolved;
  }
  return fallback;
}

export function parseAlpha(rgba: string): number {
  const match = rgba.match(/rgba\([^,]+,\s*[^,]+,\s*[^,]+,\s*([\d.]+)\)/);
  return match?.[1] ? parseFloat(match[1]) : 1;
}

export function setAlpha(rgba: string, alpha: number): string {
  if (rgba.startsWith("rgba(")) {
    return rgba.replace(
      /(rgba\([^,]+,\s*[^,]+,\s*[^,]+,\s*)([\d.]+)(\))/,
      `$1${alpha}$3`,
    );
  }
  if (rgba.startsWith("rgb(")) {
    return rgba.replace("rgb(", "rgba(").replace(")", `, ${alpha})`);
  }
  return `rgba(255,255,255,${alpha})`;
}

export function Section({
  title,
  hint,
  children,
}: {
  title: string;
  hint?: React.ReactNode;
  children: React.ReactNode;
}) {
  return (
    <div className="space-y-2.5">
      <div className="flex items-baseline justify-between gap-2">
        <h3 className="text-xs font-medium uppercase tracking-wider text-muted-foreground">
          {title}
        </h3>
        {hint ? <span className="shrink-0 text-[11px] text-muted-foreground/60">{hint}</span> : null}
      </div>
      {children}
    </div>
  );
}

export function SliderRow({
  label,
  value,
  min,
  max,
  step,
  onChange,
  suffix = "rem",
  formatter,
}: {
  label: string;
  value: number;
  min: number;
  max: number;
  step: number;
  onChange: (value: number) => void;
  suffix?: string;
  formatter?: (value: number) => string;
}) {
  const display = formatter
    ? formatter(value)
    : Number.isInteger(value)
      ? String(value)
      : value.toFixed(3);
  return (
    <label className="flex flex-col gap-1.5">
      <span className="flex items-center justify-between gap-2">
        <span className="text-xs text-muted-foreground">{label}</span>
        <span className="font-mono text-[11px] tabular-nums text-muted-foreground/80">
          {display}
          {suffix}
        </span>
      </span>
      <input
        type="range"
        min={min}
        max={max}
        step={step}
        value={value}
        onChange={(e) => onChange(parseFloat(e.target.value))}
        className="h-1.5 w-full cursor-pointer appearance-none rounded-full bg-border accent-primary"
      />
    </label>
  );
}

export function SelectRow({
  label,
  value,
  options,
  onChange,
}: {
  label: string;
  value: string;
  options: { value: string; label: string }[];
  onChange: (value: string) => void;
}) {
  return (
    <div className="flex items-center justify-between gap-3">
      <span className="min-w-0 flex-1 text-xs text-muted-foreground">{label}</span>
      <Select value={value} onValueChange={onChange}>
        <SelectTrigger className="h-(--control-h-sm) w-36 shrink-0 text-xs">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          {options.map((option) => (
            <SelectItem key={option.value} value={option.value}>
              {option.label}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
    </div>
  );
}

export function ColorRow({
  theme,
  label,
  token,
  varName,
  fallback,
  onChange,
}: {
  theme: ThemeMode;
  label: string;
  token: unknown;
  varName: string;
  fallback: string;
  onChange: (color: string) => void;
}) {
  const mounted = useMounted();
  const stored = readThemeToken(token, theme);
  const current = stored || (mounted ? resolveRenderedColor(varName, fallback) : fallback);
  return (
    <div className="flex items-center justify-between gap-3">
      <span className="min-w-0 flex-1 truncate text-xs text-muted-foreground">{label}</span>
      <ColorPicker value={current} onChange={onChange} className="h-(--control-h-sm) shrink-0" />
    </div>
  );
}

export interface ColorPatchEntry {
  /** Path relative to the row's token group, e.g. ["ring"] */
  path: string[];
  value: unknown;
}

export interface ColorRowDef {
  label: string;
  group: string;
  path: string[];
  varName: string;
  light: string;
  dark: string;
}

/**
 * Renders a list of color rows driven by the active per-mode token set
 * (`tokens.modes.light|dark|system`). Edits only touch the active set, so the
 * three modes never interfere. `onPatch` returns extra entries to commit in
 * the SAME state update (e.g. keeping `--ring` in sync with `--primary`).
 */
export function ColorRowGroup({
  controls,
  defs,
  onPatch,
}: {
  controls: ControlContext;
  defs: ColorRowDef[];
  onPatch?: (
    def: ColorRowDef,
    color: string,
    ctx: { modeSet: ModeSetName; theme: ThemeMode },
  ) => ColorPatchEntry[];
}) {
  const { themeMode, pref, appearance, update } = controls;
  const modeSet = modeTokenSet(appearance, pref);
  return (
    <div className="space-y-2">
      {defs.map((def) => {
        const prev = modeSetToken(modeSet, def.group, def.path);
        return (
          <ColorRow
            key={`${def.group}-${def.path.join(".")}`}
            theme={themeMode}
            label={def.label}
            token={prev}
            varName={def.varName}
            fallback={themeMode === "dark" ? def.dark : def.light}
            onChange={(color) => {
              const value = modeColorValue(pref, prev, color, themeMode);
              const extras = onPatch?.(def, color, { modeSet: pref, theme: themeMode }) ?? [];
              setGroupPaths(update, [
                { group: "modes", path: [pref, def.group, ...def.path], value },
                ...extras.map((extra) => ({
                  group: "modes",
                  path: [pref, ...extra.path],
                  value: extra.value,
                })),
              ]);
            }}
          />
        );
      })}
    </div>
  );
}