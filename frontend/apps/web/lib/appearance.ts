export type ThemeMode = "light" | "dark";
export type ThemePreference = ThemeMode | "system";
export type ModeSetName = ThemePreference;
export type ShadowPreset = "subtle" | "soft" | "bold" | "glass";
export type AppearanceSetting = Record<string, unknown>;

/**
 * 缩放比例阶梯：控制根节点 font-size（rem 基准 px = 16px × zoom），
 * 所有 rem 尺寸随之下缩放。仅允许这五档。
 */
export const ZOOM_LEVELS = [0.8, 0.9, 1, 1.1, 1.25] as const;
export type ZoomLevel = (typeof ZOOM_LEVELS)[number];
export const ZOOM_DEFAULT: ZoomLevel = 1;

/**
 * 主题 Cookie（由根布局内联 theme-init 脚本在首帧前写入）：
 * - THEME_COOKIE 记录用户活动主题偏好（light/dark/system）；
 * - THEME_MODE_COOKIE 记录预解析出的实际明暗（light/dark，system 已按 OS 解析）。
 * SSR 读这两个 cookie 渲染 <html> 的 dark class 与外观 CSS 变量，与客户端
 * AppearanceProvider 水合后的计算结果完全一致，消除刷新时的明暗/布局跳变。
 */
export const THEME_COOKIE = "drizzlepal_theme";
export const THEME_MODE_COOKIE = "drizzlepal_theme_mode";

/** 把任意输入吸附到最近的合法缩放档位。 */
export function normalizeZoom(value: unknown): ZoomLevel {
  if (typeof value === "number" && Number.isFinite(value)) {
    let closest: ZoomLevel = ZOOM_DEFAULT;
    let best = Number.POSITIVE_INFINITY;
    for (const level of ZOOM_LEVELS) {
      const distance = Math.abs(level - value);
      if (distance < best) {
        best = distance;
        closest = level;
      }
    }
    return closest;
  }
  return ZOOM_DEFAULT;
}

/** 缩放档位对应的根节点 font-size。 */
export function rootFontSizeForZoom(zoom: number): string {
  return `${round3(16 * zoom)}px`;
}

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
  const setting = isRecord(value) ? value : null;
  if (!setting) return null;
  return { ...normalizeAppearanceSetting(setting), zoom: normalizeZoom(setting.zoom) };
}

/** 站点品牌（网页标题 + 各尺寸图标 URL），存于 ui.appearance 的 branding 字段。 */
export interface Branding {
  title: string;
  description?: string;
  icons: {
    svg: string;
    ico: string;
    icon16: string;
    icon32: string;
    iconApple: string;
    icon192: string;
    icon512: string;
  };
}

export const BRANDING_DEFAULTS: Branding = {
  title: "Drizzlepal",
  description: "DrizzlePal — 内容分享与工具分享平台，提供内容发布、实用工具导航与站点运营大屏能力。",
  icons: {
    svg: "/favicon.svg",
    ico: "/favicon.ico",
    icon16: "/favicon-16x16.png",
    icon32: "/favicon-32x32.png",
    iconApple: "/apple-touch-icon.png",
    icon192: "/android-chrome-192x192.png",
    icon512: "/android-chrome-512x512.png",
  },
};

/** 从外观记录解析品牌配置，未配置的字段回落默认值。 */
export function resolveBranding(setting: AppearanceSetting | null): Branding {
  const node = isRecord(setting) && isRecord(setting.branding) ? setting.branding : {};
  const icons = isRecord(node.icons) ? node.icons : {};
  const str = (value: unknown, fallback: string | undefined): string => {
    if (typeof value !== "string") return fallback ?? "";
    const trimmed = value.trim();
    return trimmed === "" ? (fallback ?? "") : trimmed;
  };
  return {
    title: str(node.title, BRANDING_DEFAULTS.title),
    description: str(node.description, BRANDING_DEFAULTS.description),
    icons: {
      svg: str(icons.svg, BRANDING_DEFAULTS.icons.svg),
      ico: str(icons.ico, BRANDING_DEFAULTS.icons.ico),
      icon16: str(icons.icon16, BRANDING_DEFAULTS.icons.icon16),
      icon32: str(icons.icon32, BRANDING_DEFAULTS.icons.icon32),
      iconApple: str(icons.iconApple, BRANDING_DEFAULTS.icons.iconApple),
      icon192: str(icons.icon192, BRANDING_DEFAULTS.icons.icon192),
      icon512: str(icons.icon512, BRANDING_DEFAULTS.icons.icon512),
    },
  };
}

const MODE_COLOR_GROUPS = ["base", "brand", "status", "surface", "border"] as const;

function isColorPair(value: unknown): value is { light?: unknown; dark?: unknown } {
  return isRecord(value) && (typeof value.light === "string" || typeof value.dark === "string");
}

function splitLegacyColorTree(
  node: Record<string, unknown>,
): { light: Record<string, unknown>; dark: Record<string, unknown> } {
  const light: Record<string, unknown> = {};
  const dark: Record<string, unknown> = {};
  for (const [key, value] of Object.entries(node)) {
    if (isColorPair(value)) {
      if (typeof value.light === "string") light[key] = value.light;
      if (typeof value.dark === "string") dark[key] = value.dark;
    } else if (isRecord(value)) {
      const sub = splitLegacyColorTree(value);
      if (Object.keys(sub.light).length > 0) light[key] = sub.light;
      if (Object.keys(sub.dark).length > 0) dark[key] = sub.dark;
    } else if (typeof value === "string") {
      light[key] = value;
      dark[key] = value;
    }
  }
  return { light, dark };
}

/**
 * Migrate the legacy `tokens.base/brand/...` tree (each color stored as a
 * `{ light, dark }` pair) into three independent mode sets:
 * `tokens.modes.light`, `tokens.modes.dark` and `tokens.modes.system`.
 * The system set keeps the original pair so it can follow the OS light/dark.
 */
export function normalizeAppearanceSetting(setting: AppearanceSetting): AppearanceSetting {
  const tokens = isRecord(setting.tokens) ? setting.tokens : {};
  if (isRecord(tokens.modes)) return setting;

  const legacy: Record<string, unknown> = {};
  let hasLegacy = false;
  for (const group of MODE_COLOR_GROUPS) {
    if (isRecord(tokens[group])) {
      legacy[group] = tokens[group];
      hasLegacy = true;
    }
  }
  if (!hasLegacy) return setting;

  const light: Record<string, unknown> = {};
  const dark: Record<string, unknown> = {};
  for (const [group, tree] of Object.entries(legacy)) {
    if (!isRecord(tree)) continue;
    const parts = splitLegacyColorTree(tree);
    if (Object.keys(parts.light).length > 0) light[group] = parts.light;
    if (Object.keys(parts.dark).length > 0) dark[group] = parts.dark;
  }

  const modes: Record<string, unknown> = { system: { ...legacy } };
  if (Object.keys(light).length > 0) modes.light = light;
  if (Object.keys(dark).length > 0) modes.dark = dark;

  const nextTokens: Record<string, unknown> = { ...tokens, modes };
  for (const group of MODE_COLOR_GROUPS) {
    delete nextTokens[group];
  }
  return { ...setting, tokens: nextTokens };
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
 * Patch ONLY the given theme's side of a color-pair token (used by the
 * "system" mode set). The untouched side keeps its existing value or stays
 * empty, so "系统" edits never leak into the other OS scheme.
 */
export function patchThemeValue(
  value: unknown,
  next: string,
  theme: ThemeMode,
): Record<string, string> {
  const prev = isRecord(value) ? value : {};
  const result: Record<string, string> = {};
  for (const [key, entry] of Object.entries(prev)) {
    if (typeof entry === "string") result[key] = entry;
  }
  result[theme] = next;
  return result;
}

/**
 * Resolve a token read from the active mode set: plain string for the
 * light/dark sets, `{ [theme]: value }` side for the system set.
 */
export function readModeToken(
  modes: Record<string, unknown> | null,
  pref: ThemePreference,
  theme: ThemeMode,
  group: string,
  path: string[],
): string {
  if (!modes) return "";
  const set = isRecord(modes[pref]) ? modes[pref] : null;
  if (!set) return "";
  const value = readPath(set, [group, ...path]);
  if (pref === "system") return themeValue(value, theme) ?? "";
  return typeof value === "string" ? value : "";
}

/**
 * Returns the active per-mode token set (`tokens.modes.light|dark|system`).
 */
export function modeTokenSet(
  appearance: AppearanceSetting,
  pref: ThemePreference,
): Record<string, unknown> {
  const tokens = isRecord(appearance.tokens) ? appearance.tokens : {};
  const modes = isRecord(tokens.modes) ? tokens.modes : {};
  const set = isRecord(modes[pref]) ? modes[pref] : {};
  return set;
}

/**
 * Read a raw token inside a specific mode set (path relative to the group).
 */
export function modeSetToken(
  modeSet: Record<string, unknown> | null,
  group: string,
  path: string[],
): unknown {
  if (!modeSet) return undefined;
  return readPath(modeSet, [group, ...path]);
}

/**
 * Shape a color write for the active mode set: plain string when editing the
 * light/dark sets, a `{ light, dark }` pair (only the current side touched)
 * when editing the system set.
 */
export function modeColorValue(
  modeSet: ModeSetName,
  prev: unknown,
  next: string,
  theme: ThemeMode,
): unknown {
  return modeSet === "system" ? patchThemeValue(prev, next, theme) : next;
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

/**
 * Build the CSS variable overrides for the active appearance.
 * `pref` is the actively chosen mode preference; when omitted it falls back to
 * the value persisted in the setting (used for the server-rendered first
 * paint). The active per-mode token set is always selected by `pref` so tokens
 * always match the rendered scheme.
 */
export function buildAppearanceCssVars(
  setting: AppearanceSetting | null,
  theme: ThemeMode,
  pref?: ThemePreference,
): Record<string, string> {
  if (!setting) return {};

  const tokens = isRecord(setting.tokens) ? setting.tokens : null;
  const modes = tokens && isRecord(tokens.modes) ? tokens.modes : null;
  const effectivePref = pref ?? resolveAppearanceThemePreference(setting);
  const radius = tokens && isRecord(tokens.radius) ? tokens.radius : null;
  const type = tokens && isRecord(tokens.type) ? tokens.type : null;
  const density = tokens && isRecord(tokens.density) ? tokens.density : null;
  const shadowGroup = tokens && isRecord(tokens.shadow) ? tokens.shadow : null;
  const vars: Record<string, string> = {};

  const setVar = (name: string, value: string | number | undefined | null) => {
    if (value !== undefined && value !== null && value !== "") vars[name] = String(value);
  };

  const get = (group: string, path: string[]) =>
    readModeToken(modes, effectivePref, theme, group, path);

  if (typeof setting.radius === "string") {
    setVar("--radius", setting.radius);
  }

  setVar("--background", get("base", ["background"]));
  setVar("--foreground", get("base", ["foreground"]));
  setVar("--card", get("base", ["card"]));
  setVar("--popover", get("base", ["popover"]));
  setVar("--primary", get("base", ["primary"]));
  setVar("--secondary", get("base", ["secondary"]));
  setVar("--muted", get("base", ["muted"]));
  setVar("--accent", get("base", ["accent"]));
  setVar("--destructive", get("base", ["destructive"]));
  setVar("--border", get("base", ["border"]));
  setVar("--input", get("base", ["input"]));
  setVar("--ring", get("base", ["ring"]));
  setVar("--muted-foreground", get("base", ["mutedForeground"]));
  setVar("--secondary-foreground", get("base", ["secondaryForeground"]));
  setVar("--accent-foreground", get("base", ["accentForeground"]));
  setVar("--sidebar", get("base", ["sidebar", "background"]));
  setVar("--sidebar-foreground", get("base", ["sidebar", "foreground"]));
  setVar("--sidebar-border", get("base", ["sidebar", "border"]));
  setVar("--sidebar-accent", get("base", ["sidebar", "accent"]));

  // Legacy Apple-style aliases so older surfaces stay in sync.
  setVar("--bg", get("base", ["background"]));
  setVar("--text", get("base", ["foreground"]));
  setVar("--text-muted", get("base", ["mutedForeground"]));
  setVar("--neu-white", get("base", ["card"]));
  setVar("--neu-border", get("base", ["border"]));

  // Chart palette: write both the shadcn and the dp token namespaces.
  for (const i of ["1", "2", "3", "4", "5"] as const) {
    const chart = get("base", ["chart", i]);
    setVar(`--chart-${i}`, chart);
    setVar(`--dp-color-chart-${i}`, chart);
  }

  setVar("--bg", get("brand", ["bg"]));
  setVar("--mint", get("brand", ["mint"]));
  setVar("--lavender", get("brand", ["lavender"]));
  setVar("--coral", get("brand", ["coral"]));
  setVar("--text", get("brand", ["text"]));
  setVar("--text-muted", get("brand", ["textMuted"]));
  setVar("--neu-white", get("brand", ["neuWhite"]));
  setVar("--neu-border", get("brand", ["neuBorder"]));

  setVar("--dp-status-success", get("status", ["success"]));
  setVar("--dp-status-running", get("status", ["running"]));
  setVar("--dp-status-warning", get("status", ["warning"]));
  setVar("--dp-status-danger", get("status", ["danger"]));

  setVar("--dp-surface-1", get("surface", ["surface1"]));
  setVar("--dp-surface-2", get("surface", ["surface2"]));
  setVar("--dp-surface-inset", get("surface", ["inset"]));
  setVar("--dp-table-header", get("surface", ["tableHeader"]));
  setVar("--dp-table-row-hover", get("surface", ["tableRowHover"]));
  setVar("--dp-overlay", get("surface", ["overlay"]));
  setVar("--neu-white", get("surface", ["surface1"]));

  setVar("--dp-border-subtle", get("border", ["subtle"]));
  setVar("--dp-border-strong", get("border", ["strong"]));
  setVar("--neu-border", get("border", ["subtle"]));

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