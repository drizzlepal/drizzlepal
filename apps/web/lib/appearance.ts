export type ThemeMode = "light" | "dark";
export type ThemePreference = ThemeMode | "system";
export type AppearanceSetting = Record<string, unknown>;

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
] as const;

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
  const shadow = tokens && isRecord(tokens.shadow) ? tokens.shadow : null;
  const vars: Record<string, string> = {};

  const setVar = (name: string, value: string | undefined) => {
    if (value) vars[name] = value;
  };

  if (typeof setting.radius === "string") {
    setVar("--radius", setting.radius);
  }

  if (base) {
    setVar("--background", themeValue(base.background, theme));
    setVar("--foreground", themeValue(base.foreground, theme));
    setVar("--card", themeValue(base.card, theme));
    setVar("--popover", themeValue(base.popover, theme));
    setVar("--primary", themeValue(base.primary, theme));
    setVar("--secondary", themeValue(base.secondary, theme));
    setVar("--muted", themeValue(base.muted, theme));
    setVar("--accent", themeValue(base.accent, theme));
    setVar("--destructive", themeValue(base.destructive, theme));
    setVar("--border", themeValue(base.border, theme));
    setVar("--input", themeValue(base.input, theme));
    setVar("--ring", themeValue(base.ring, theme));
    setVar("--sidebar", themeValue(readPath(base, ["sidebar", "background"]), theme));
    setVar("--sidebar-foreground", themeValue(readPath(base, ["sidebar", "foreground"]), theme));
    setVar("--sidebar-border", themeValue(readPath(base, ["sidebar", "border"]), theme));
    setVar("--chart-1", themeValue(readPath(base, ["chart", "1"]), theme));
    setVar("--chart-2", themeValue(readPath(base, ["chart", "2"]), theme));
    setVar("--chart-3", themeValue(readPath(base, ["chart", "3"]), theme));
    setVar("--chart-4", themeValue(readPath(base, ["chart", "4"]), theme));
    setVar("--chart-5", themeValue(readPath(base, ["chart", "5"]), theme));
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

  if (shadow) {
    setVar("--shadow-drop", themeValue(shadow.drop, theme));
    setVar("--shadow-inner", themeValue(shadow.inner, theme));
    setVar("--shadow-raise", themeValue(shadow.raise, theme));
    setVar("--shadow-press", themeValue(shadow.press, theme));
    setVar("--shadow-glass", themeValue(shadow.glass, theme));
  }

  return vars;
}
