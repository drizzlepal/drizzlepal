export type ThemeMode = "light" | "dark";
export type ThemePreference = ThemeMode | "system";
export type ShadowPreset = "subtle" | "soft" | "bold" | "glass";
export type AppearanceSetting = Record<string, unknown>;

export const TYPE_LEVELS = ["xs", "sm", "md", "lg", "xl", "display"] as const;
export type TypeLevel = (typeof TYPE_LEVELS)[number];

export const TYPE_SIZE_DEFAULT: Record<TypeLevel, number> = {
  xs: 0.6875,
  sm: 0.8125,
  md: 0.875,
  lg: 1,
  xl: 1.25,
  display: 1.75,
};

export const RADIUS_DEFAULT = {
  control: 0.625,
  surface: 0.875,
  dialog: 1,
};

/**
 * Every CSS variable the appearance system can write. Used both to drive the
 * builder output and to clear all inline overrides when a session resets.
 */
export const APPEARANCE_VAR_NAMES = [
  "--background",
  "--foreground",
  "--card",
  "--popover",
  "--primary",
  "--secondary",
  "--muted",
  "--accent",
  "--destructive",
  "--border",
  "--input",
  "--ring",
  "--sidebar",
  "--sidebar-foreground",
  "--sidebar-border",
  "--chart-1",
  "--chart-2",
  "--chart-3",
  "--chart-4",
  "--chart-5",
  "--bg",
  "--mint",
  "--lavender",
  "--coral",
  "--text",
  "--text-muted",
  "--neu-white",
  "--neu-border",
  "--shadow-drop",
  "--shadow-inner",
  "--shadow-raise",
  "--shadow-press",
  "--shadow-glass",
  "--muted-foreground",
  "--secondary-foreground",
  "--accent-foreground",
  "--sidebar-accent",
  "--dp-color-chart-1",
  "--dp-color-chart-2",
  "--dp-color-chart-3",
  "--dp-color-chart-4",
  "--dp-color-chart-5",
  "--dp-status-success",
  "--dp-status-running",
  "--dp-status-warning",
  "--dp-status-danger",
  "--dp-surface-1",
  "--dp-surface-2",
  "--dp-surface-inset",
  "--dp-table-header",
  "--dp-table-row-hover",
  "--dp-overlay",
  "--dp-border-subtle",
  "--dp-border-strong",
  "--dp-radius-control",
  "--dp-radius-surface",
  "--dp-radius-dialog",
  "--neu-radius",
  "--neu-radius-lg",
  "--neu-radius-md",
  "--neu-radius-sm",
  "--neu-radius-xs",
  "--dp-font-size-xs",
  "--dp-font-size-sm",
  "--dp-font-size-md",
  "--dp-font-size-lg",
  "--dp-font-size-xl",
  "--dp-font-size-display",
  "--control-h-xs",
  "--control-h-sm",
  "--control-h-md",
  "--control-h-lg",
  "--dp-space-page",
  "--dp-space-section",
  "--dp-shadow-surface",
  "--dp-shadow-control",
  "--dp-shadow-overlay",
  "--dp-shadow-sticky",
] as const;

export const SHADOW_PRESET_ALPHAS: Record<
  ShadowPreset,
  Record<ThemeMode, { surface: number; control: number; overlay: number; sticky: number; inner: number }>
> = {
  subtle: {
    light: { surface: 0.03, control: 0.015, overlay: 0.07, sticky: 0.05, inner: 0.95 },
    dark: { surface: 0.2, control: 0.12, overlay: 0.3, sticky: 0.24, inner: 0.1 },
  },
  soft: {
    light: { surface: 0.08, control: 0.04, overlay: 0.18, sticky: 0.16, inner: 0.8 },
    dark: { surface: 0.34, control: 0.28, overlay: 0.48, sticky: 0.55, inner: 0.06 },
  },
  bold: {
    light: { surface: 0.15, control: 0.09, overlay: 0.28, sticky: 0.24, inner: 0.65 },
    dark: { surface: 0.5, control: 0.44, overlay: 0.62, sticky: 0.7, inner: 0.04 },
  },
  glass: {
    light: { surface: 0.06, control: 0.03, overlay: 0.15, sticky: 0.11, inner: 0.95 },
    dark: { surface: 0.32, control: 0.24, overlay: 0.5, sticky: 0.6, inner: 0.16 },
  },
};

export function isRecord(value: unknown): value is Record<string, unknown> {
  return Boolean(value) && typeof value === "object" && !Array.isArray(value);
}

export function toAppearanceSetting(value: unknown): AppearanceSetting | null {
  return isRecord(value) ? value : null;
}

function readPath(source: Record<string, unknown>, path: string[]): unknown {
  let current: unknown = source;
  for (const segment of path) {
    if (!isRecord(current)) return undefined;
    current = current[segment];
  }
  return current;
}

function themeValue(value: unknown, theme: ThemeMode): string | undefined {
  if (typeof value === "string") return value;
  if (isRecord(value)) {
    const candidate = value[theme];
    return typeof candidate === "string" ? candidate : undefined;
  }
  return undefined;
}

export function readThemeToken(token: unknown, theme: ThemeMode): string {
  return themeValue(token, theme) ?? "";
}

export function appearanceGroup(
  setting: AppearanceSetting,
  name: string,
): Record<string, unknown> | null {
  if (!isRecord(setting.tokens)) return null;
  const group = setting.tokens[name];
  return isRecord(group) ? group : null;
}

export function appearanceGroupToken(
  setting: AppearanceSetting,
  group: string,
  path: string[],
): unknown {
  return readPath(appearanceGroup(setting, group) ?? {}, path);
}

export function round3(value: number): number {
  return Math.round(value * 1000) / 1000;
}

export function toRem(value: number): string {
  return `${round3(value)}rem`;
}

export function toNumber(value: unknown, fallback: number): number {
  if (typeof value === "number" && Number.isFinite(value)) return value;
  if (typeof value === "string") {
    const parsed = Number.parseFloat(value);
    if (Number.isFinite(parsed)) return parsed;
  }
  return fallback;
}

export function shadowPresetValue(value: unknown): ShadowPreset {
  return value === "subtle" || value === "bold" || value === "glass" ? value : "soft";
}

/**
 * Build a { light, dark } color pair for a token, keeping the untouched theme's
 * existing value and applying the new color to the current theme. When neither
 * side was configured before, both sides adopt the new color.
 */
export function patchThemeValue(
  value: unknown,
  next: string,
): { light: string; dark: string } {
  const light = isRecord(value) && typeof value.light === "string" ? value.light : next;
  const dark = isRecord(value) && typeof value.dark === "string" ? value.dark : next;
  return { light: next || light, dark: next || dark };
}

export interface ShadowShadeToken {
  surface: string;
  control: string;
  overlay: string;
  sticky: string;
  drop: string;
  raise: string;
  glass: string;
  press: string;
  inner: string;
}

export function resolveShadowTokens(
  preset: ShadowPreset,
  intensity: number,
): Record<ThemeMode, ShadowShadeToken> {
  const scaleAlpha = (value: number) => Math.min(0.95, Math.max(0, value * intensity));
  const result = {} as Record<ThemeMode, ShadowShadeToken>;

  for (const theme of ["light", "dark"] as const) {
    const a = SHADOW_PRESET_ALPHAS[preset][theme];
    const surface = scaleAlpha(a.surface);
    const control = scaleAlpha(a.control);
    const overlay = scaleAlpha(a.overlay);
    const sticky = scaleAlpha(a.sticky);
    const inner = a.inner;

    result[theme] = {
      surface: `0 1.125rem 3rem rgba(0, 0, 0, ${round3(surface)})`,
      control: `inset 0 0.0625rem 0 rgba(255, 255, 255, ${round3(
        inner,
      )}), 0 0.5rem 1.5rem rgba(0, 0, 0, ${round3(control)})`,
      overlay: `0 1.875rem 5rem rgba(0, 0, 0, ${round3(overlay)})`,
      sticky: `inset 0 0.0625rem 0 rgba(255, 255, 255, ${round3(
        inner,
      )}), 0 0.75rem 1rem -0.375rem rgba(0, 0, 0, ${round3(sticky)})`,
      drop: `0 1rem 2.5rem rgba(0, 0, 0, ${round3(surface)})`,
      raise: `0 1.5rem 4rem rgba(0, 0, 0, ${round3(overlay)})`,
      glass: `0 1.375rem 3.75rem rgba(0, 0, 0, ${round3(overlay)})`,
      press: `inset 0 0.0625rem 0 rgba(255, 255, 255, ${round3(
        inner,
      )}), 0 0.25rem 1.125rem rgba(0, 0, 0, ${round3(control)})`,
      inner: `inset 0 0.0625rem 0 rgba(255, 255, 255, ${round3(inner)})`,
    };
  }

  return result;
}

export function resolveAppearanceThemePreference(
  setting: AppearanceSetting | null,
): ThemePreference {
  if (!setting) return "dark";
  return setting.enableSystemTheme === true
    ? "system"
    : setting.defaultTheme === "light"
      ? "light"
      : "dark";
}

export function resolveAppearanceServerMode(
  setting: AppearanceSetting | null,
): ThemeMode {
  if (!setting) return "dark";
  return setting.defaultTheme === "light" ? "light" : "dark";
}

export function buildAppearanceCssVars(
  setting: AppearanceSetting | null,
  theme: ThemeMode,
): Record<string, string> {
  if (!setting) return {};

  const tokens = isRecord(setting.tokens) ? setting.tokens : null;
  const base = tokens && isRecord(tokens.base) ? tokens.base : null;
  const brand = tokens && isRecord(tokens.brand) ? tokens.brand : null;
  const shadowGroup = tokens && isRecord(tokens.shadow) ? tokens.shadow : null;
  const status = tokens && isRecord(tokens.status) ? tokens.status : null;
  const surface = tokens && isRecord(tokens.surface) ? tokens.surface : null;
  const borderGroup = tokens && isRecord(tokens.border) ? tokens.border : null;
  const radius = tokens && isRecord(tokens.radius) ? tokens.radius : null;
  const type = tokens && isRecord(tokens.type) ? tokens.type : null;
  const density = tokens && isRecord(tokens.density) ? tokens.density : null;
  const vars: Record<string, string> = {};

  const setVar = (name: string, value: string | number | undefined | null) => {
    if (value !== undefined && value !== null && value !== "") vars[name] = String(value);
  };

  if (typeof setting.radius === "string") {
    setVar("--radius", setting.radius);
  }

  if (base) {
    const get = (path: string[]) => themeValue(readPath(base, path), theme);
    setVar("--background", get(["background"]));
    setVar("--foreground", get(["foreground"]));
    setVar("--card", get(["card"]));
    setVar("--popover", get(["popover"]));
    setVar("--primary", get(["primary"]));
    setVar("--secondary", get(["secondary"]));
    setVar("--muted", get(["muted"]));
    setVar("--accent", get(["accent"]));
    setVar("--destructive", get(["destructive"]));
    setVar("--border", get(["border"]));
    setVar("--input", get(["input"]));
    setVar("--ring", get(["ring"]));
    setVar("--muted-foreground", get(["mutedForeground"]));
    setVar("--secondary-foreground", get(["secondaryForeground"]));
    setVar("--accent-foreground", get(["accentForeground"]));
    setVar("--sidebar", get(["sidebar", "background"]));
    setVar("--sidebar-foreground", get(["sidebar", "foreground"]));
    setVar("--sidebar-border", get(["sidebar", "border"]));
    setVar("--sidebar-accent", get(["sidebar", "accent"]));

    // Legacy Apple-style aliases so older surfaces stay in sync.
    setVar("--bg", get(["background"]));
    setVar("--text", get(["foreground"]));
    setVar("--text-muted", get(["mutedForeground"]));
    setVar("--neu-white", get(["card"]));
    setVar("--neu-border", get(["border"]));

    // Chart palette: write both the shadcn and the dp token namespaces.
    for (const i of ["1", "2", "3", "4", "5"] as const) {
      const chart = get(["chart", i]);
      setVar(`--chart-${i}`, chart);
      setVar(`--dp-color-chart-${i}`, chart);
    }
  }

  if (brand) {
    setVar("--bg", themeValue(brand.bg, theme));
    setVar("--mint", themeValue(brand.mint, theme));
    setVar("--lavender", themeValue(brand.lavender, theme));
    setVar("--coral", themeValue(brand.coral, theme));
    setVar("--text", themeValue(brand.text, theme));
    setVar("--text-muted", themeValue(brand.textMuted, theme));
    setVar("--neu-white", themeValue(brand.neuWhite, theme));
    setVar("--neu-border", themeValue(brand.neuBorder, theme));
  }

  if (status) {
    setVar("--dp-status-success", themeValue(status.success, theme));
    setVar("--dp-status-running", themeValue(status.running, theme));
    setVar("--dp-status-warning", themeValue(status.warning, theme));
    setVar("--dp-status-danger", themeValue(status.danger, theme));
  }

  if (surface) {
    setVar("--dp-surface-1", themeValue(surface.surface1, theme));
    setVar("--dp-surface-2", themeValue(surface.surface2, theme));
    setVar("--dp-surface-inset", themeValue(surface.inset, theme));
    setVar("--dp-table-header", themeValue(surface.tableHeader, theme));
    setVar("--dp-table-row-hover", themeValue(surface.tableRowHover, theme));
    setVar("--dp-overlay", themeValue(surface.overlay, theme));
    setVar("--neu-white", themeValue(surface.surface1, theme));
  }

  if (borderGroup) {
    setVar("--dp-border-subtle", themeValue(borderGroup.subtle, theme));
    setVar("--dp-border-strong", themeValue(borderGroup.strong, theme));
    setVar("--neu-border", themeValue(borderGroup.subtle, theme));
  }

  if (radius) {
    const control = toRem(toNumber(radius.control, RADIUS_DEFAULT.control));
    const surfaceR = toRem(toNumber(radius.surface, RADIUS_DEFAULT.surface));
    const dialog = toRem(toNumber(radius.dialog, RADIUS_DEFAULT.dialog));
    setVar("--dp-radius-control", control);
    setVar("--neu-radius-xs", control);
    setVar("--neu-radius-sm", control);
    setVar("--dp-radius-surface", surfaceR);
    setVar("--neu-radius-md", surfaceR);
    setVar("--neu-radius-lg", surfaceR);
    setVar("--dp-radius-dialog", dialog);
    setVar("--neu-radius", dialog);
    setVar("--radius", dialog);
  }

  if (type) {
    const scale = toNumber(type.scale, 1);
    const sizes = isRecord(type.sizes) ? type.sizes : {};
    for (const level of TYPE_LEVELS) {
      setVar(`--dp-font-size-${level}`, toRem(toNumber(sizes[level], TYPE_SIZE_DEFAULT[level] * scale)));
    }
  }

  if (density) {
    const control = toNumber(density.control, 2.125);
    setVar("--control-h-md", toRem(control));
    setVar("--control-h-sm", toRem(control * 0.82));
    setVar("--control-h-xs", toRem(control * 0.7));
    setVar("--control-h-lg", toRem(control * 1.12));
    setVar("--dp-space-page", toRem(toNumber(density.page, 1.75)));
    setVar("--dp-space-section", toRem(toNumber(density.section, 1.25)));
  }

  if (shadowGroup) {
    const shadows = resolveShadowTokens(
      shadowPresetValue(shadowGroup.preset),
      toNumber(shadowGroup.intensity, 1),
    )[theme];
    setVar("--dp-shadow-surface", shadows.surface);
    setVar("--dp-shadow-control", shadows.control);
    setVar("--dp-shadow-overlay", shadows.overlay);
    setVar("--dp-shadow-sticky", shadows.sticky);
    setVar("--shadow-drop", shadows.drop);
    setVar("--shadow-raise", shadows.raise);
    setVar("--shadow-glass", shadows.glass);
    setVar("--shadow-press", shadows.press);
    setVar("--shadow-inner", shadows.inner);
  }

  return vars;
}