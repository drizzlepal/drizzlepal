import { Badge } from "@workspace/ui/components/badge";
import {
  Tooltip,
  TooltipContent,
  TooltipTrigger,
} from "@workspace/ui/components/tooltip";

interface TagProps {
  name: string;
  color?: string | null;
  description?: string | null;
  className?: string;
}

/**
 * Parse a CSS color string (hex / rgb / rgba / hsl / hsla) to RGB values.
 * Used to compute readable foreground color on top of arbitrary tag colors.
 */
function parseColorToRgb(
  color: string,
): { r: number; g: number; b: number } | null {
  const trimmed = color.trim();

  const hex = /^#?([a-f\d]{3,4}|[a-f\d]{6}|[a-f\d]{8})$/i.exec(trimmed);
  if (hex) {
    let str = hex[1]!;
    if (str.length === 3 || str.length === 4) {
      str = [...str].map((c) => c + c).join("");
    }
    return {
      r: parseInt(str.slice(0, 2), 16),
      g: parseInt(str.slice(2, 4), 16),
      b: parseInt(str.slice(4, 6), 16),
    };
  }

  const rgb = /^rgba?\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})/i.exec(
    trimmed,
  );
  if (rgb) {
    return {
      r: parseInt(rgb[1]!, 10),
      g: parseInt(rgb[2]!, 10),
      b: parseInt(rgb[3]!, 10),
    };
  }

  const hsl = /^hsla?\(\s*([\d.]+)\s*,\s*([\d.]+)%\s*,\s*([\d.]+)%/i.exec(
    trimmed,
  );
  if (hsl) {
    const h = ((parseFloat(hsl[1]!) % 360) + 360) % 360;
    const s = parseFloat(hsl[2]!) / 100;
    const l = parseFloat(hsl[3]!) / 100;
    const c = (1 - Math.abs(2 * l - 1)) * s;
    const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
    const m = l - c / 2;
    let r = 0;
    let g = 0;
    let b = 0;
    if (h < 60) {
      r = c;
      g = x;
      b = 0;
    } else if (h < 120) {
      r = x;
      g = c;
      b = 0;
    } else if (h < 180) {
      r = 0;
      g = c;
      b = x;
    } else if (h < 240) {
      r = 0;
      g = x;
      b = c;
    } else if (h < 300) {
      r = x;
      g = 0;
      b = c;
    } else {
      r = c;
      g = 0;
      b = x;
    }
    return {
      r: Math.round((r + m) * 255),
      g: Math.round((g + m) * 255),
      b: Math.round((b + m) * 255),
    };
  }

  return null;
}

/**
 * Compute a readable foreground color (black/white) for the given background.
 */
function readableTextColor(color?: string | null): string | undefined {
  if (!color) return undefined;
  const rgb = parseColorToRgb(color);
  if (!rgb) return undefined;
  const luminance = (0.299 * rgb.r + 0.587 * rgb.g + 0.114 * rgb.b) / 255;
  return luminance > 0.55
    ? "rgba(15, 23, 42, 0.92)"
    : "rgba(255, 255, 255, 0.95)";
}

export function Tag({ name, color, description, className }: TagProps) {
  const textColor = readableTextColor(color);
  const badge = (
    <Badge
      className={className}
      style={
        color
          ? { backgroundColor: color, color: textColor, borderColor: color }
          : undefined
      }
    >
      {name}
    </Badge>
  );

  if (!description) return badge;

  return (
    <Tooltip>
      <TooltipTrigger asChild>{badge}</TooltipTrigger>
      <TooltipContent className="max-w-64 rounded-(--neu-radius-md) text-left">
        {description}
      </TooltipContent>
    </Tooltip>
  );
}
