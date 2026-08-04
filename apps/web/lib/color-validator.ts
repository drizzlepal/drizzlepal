// Color validation utilities for tags and categories

const RGBA_REGEX =
  /^rgba\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*([\d.]+)\s*\)$/;

export const COLOR_ERROR_MESSAGES = {
  INVALID_FORMAT: "颜色格式无效，请使用 rgba(r, g, b, a) 格式",
} as const;

export function isValidRgbaColor(color: string): boolean {
  const match = RGBA_REGEX.exec(color);
  if (!match) return false;

  const r = match[1];
  const g = match[2];
  const b = match[3];
  const a = match[4];

  if (
    r === undefined ||
    g === undefined ||
    b === undefined ||
    a === undefined
  ) {
    return false;
  }

  const rVal = parseInt(r, 10);
  const gVal = parseInt(g, 10);
  const bVal = parseInt(b, 10);
  const aVal = parseFloat(a);

  if (rVal < 0 || rVal > 255) return false;
  if (gVal < 0 || gVal > 255) return false;
  if (bVal < 0 || bVal > 255) return false;
  if (aVal < 0 || aVal > 1) return false;

  return true;
}

export function validateColor(color: string): string | null {
  if (!isValidRgbaColor(color)) {
    return COLOR_ERROR_MESSAGES.INVALID_FORMAT;
  }
  return null;
}
