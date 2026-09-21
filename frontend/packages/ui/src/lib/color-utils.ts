const LEGACY_COLOR_MAP: Record<string, string> = {
  red: "rgba(239, 68, 68, 1)",
  orange: "rgba(249, 115, 22, 1)",
  green: "rgba(34, 197, 94, 1)",
  blue: "rgba(59, 130, 246, 1)",
  purple: "rgba(168, 85, 247, 1)",
  cyan: "rgba(6, 182, 212, 1)",
  gray: "rgba(107, 114, 128, 1)",
};

const RGBA_REGEX =
  /^rgba\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*([\d.]+)\s*\)$/;

function convertLegacyToRgba(color: string): string {
  return LEGACY_COLOR_MAP[color] || color;
}

export function isLegacyColor(color: string): boolean {
  return !RGBA_REGEX.test(color) && color in LEGACY_COLOR_MAP;
}

function extractRgbFromRgba(
  color: string,
): { r: number; g: number; b: number } | null {
  const match = RGBA_REGEX.exec(color);
  if (!match) return null;

  return {
    r: parseInt(match[1]!, 10),
    g: parseInt(match[2]!, 10),
    b: parseInt(match[3]!, 10),
  };
}

function darkenColor(color: string, factor: number): string {
  const rgb = extractRgbFromRgba(color);
  if (!rgb) return color;

  const r = Math.round(rgb.r * (1 - factor));
  const g = Math.round(rgb.g * (1 - factor));
  const b = Math.round(rgb.b * (1 - factor));

  return `rgba(${r}, ${g}, ${b}, 1)`;
}

function normalizeToRgba(color: string): string {
  if (RGBA_REGEX.test(color)) {
    return color;
  }
  return convertLegacyToRgba(color);
}

export function getRgbaBackground(color: string): string {
  const normalizedColor = normalizeToRgba(color);
  const rgb = extractRgbFromRgba(normalizedColor);
  if (!rgb) return "rgba(128, 128, 128, 0.1)";

  return `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0.1)`;
}

export function getRgbaTextColor(color: string): string {
  const normalizedColor = normalizeToRgba(color);
  const darkenedColor = darkenColor(normalizedColor, 0.4);
  return darkenedColor;
}

export function getRgbaBorderColor(color: string): string {
  const normalizedColor = normalizeToRgba(color);
  const rgb = extractRgbFromRgba(normalizedColor);
  if (!rgb) return "rgba(128, 128, 128, 0.35)";

  return `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0.35)`;
}

export function getColorStyle(color: string): string {
  const background = getRgbaBackground(color);
  const textColor = getRgbaTextColor(color);
  const borderColor = getRgbaBorderColor(color);

  return `background:${background};color:${textColor};border-color:${borderColor};`;
}

export function getColorInlineStyle(color: string) {
  const normalizedColor = normalizeToRgba(color);
  const rgb = extractRgbFromRgba(normalizedColor);

  if (!rgb) {
    return {
      backgroundColor: "rgba(128, 128, 128, 0.1)",
      color: "rgba(107, 114, 128, 1)",
      borderColor: "rgba(128, 128, 128, 0.35)",
    };
  }

  return {
    backgroundColor: `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0.1)`,
    color: darkenColor(normalizedColor, 0.4),
    borderColor: `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0.35)`,
  };
}

export function getColorValue(color: string): string {
  const normalizedColor = normalizeToRgba(color);
  const rgb = extractRgbFromRgba(normalizedColor);

  if (!rgb) {
    return "#6b7280";
  }

  const toHex = (n: number) => n.toString(16).padStart(2, "0");
  return `#${toHex(rgb.r)}${toHex(rgb.g)}${toHex(rgb.b)}`;
}

export const RGBA_COLOR_OPTIONS = [
  { value: "rgba(239, 68, 68, 1)", label: "红色" },
  { value: "rgba(249, 115, 22, 1)", label: "橙色" },
  { value: "rgba(34, 197, 94, 1)", label: "绿色" },
  { value: "rgba(59, 130, 246, 1)", label: "蓝色" },
  { value: "rgba(168, 85, 247, 1)", label: "紫色" },
  { value: "rgba(6, 182, 212, 1)", label: "青色" },
  { value: "rgba(107, 114, 128, 1)", label: "灰色" },
] as const;
