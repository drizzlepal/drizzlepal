"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Badge } from "@workspace/ui/components/badge";
import { Input } from "@workspace/ui/components/input";
import { Popover, PopoverContent, PopoverTrigger } from "@workspace/ui/components/popover";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { Tooltip, TooltipContent, TooltipTrigger } from "@workspace/ui/components/tooltip";

export interface ColorPickerProps {
  /** Current color value in rgba format */
  value: string;
  /** Callback when color changes */
  onChange: (color: string) => void;
  /** Label text for preview */
  previewLabel?: string;
  /** Custom className */
  className?: string;
}

/**
 * Preset color options for quick selection
 */
const PRESET_COLORS = [
  { value: "rgba(239, 68, 68, 1)", label: "红色" },
  { value: "rgba(249, 115, 22, 1)", label: "橙色" },
  { value: "rgba(34, 197, 94, 1)", label: "绿色" },
  { value: "rgba(59, 130, 246, 1)", label: "蓝色" },
  { value: "rgba(168, 85, 247, 1)", label: "紫色" },
  { value: "rgba(6, 182, 212, 1)", label: "青色" },
  { value: "rgba(107, 114, 128, 1)", label: "灰色" },
] as const;

interface HSV {
  h: number;
  s: number;
  v: number;
}

interface RGB {
  r: number;
  g: number;
  b: number;
}

interface HSL {
  h: number;
  s: number;
  l: number;
}

/**
 * Clamp value to valid range
 */
function clamp(value: number, min: number, max: number): number {
  return Math.min(Math.max(value, min), max);
}

/**
 * Parse a CSS color string (hex / rgb / rgba / hsl / hsla) to RGBA values
 */
function parseColor(
  color: string,
): { r: number; g: number; b: number; a: number } | null {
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
      a: str.length === 8 ? parseInt(str.slice(6, 8), 16) / 255 : 1,
    };
  }

  const rgb = /^rgba?\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*(?:,\s*([\d.]+)\s*)?\)$/i.exec(trimmed);
  if (rgb) {
    return {
      r: parseInt(rgb[1]!, 10),
      g: parseInt(rgb[2]!, 10),
      b: parseInt(rgb[3]!, 10),
      a: rgb[4] !== undefined ? parseFloat(rgb[4]!) : 1,
    };
  }

  const hsl = /^hsla?\(\s*([\d.]+)\s*,\s*([\d.]+)%\s*,\s*([\d.]+)%\s*(?:,\s*([\d.]+)\s*)?\)$/i.exec(trimmed);
  if (hsl) {
    const c = hslToRgb(parseFloat(hsl[1]!), parseFloat(hsl[2]!), parseFloat(hsl[3]!));
    return {
      r: c.r,
      g: c.g,
      b: c.b,
      a: hsl[4] !== undefined ? parseFloat(hsl[4]!) : 1,
    };
  }

  return null;
}

/**
 * Convert RGB values to rgba string
 */
function toRgba(r: number, g: number, b: number, a: number): string {
  return `rgba(${r}, ${g}, ${b}, ${a})`;
}

/**
 * RGB to HSV
 */
function rgbToHsv(r: number, g: number, b: number): HSV {
  const rr = r / 255;
  const gg = g / 255;
  const bb = b / 255;
  const max = Math.max(rr, gg, bb);
  const min = Math.min(rr, gg, bb);
  const d = max - min;
  let h = 0;
  if (d !== 0) {
    if (max === rr) h = ((gg - bb) / d) % 6;
    else if (max === gg) h = (bb - rr) / d + 2;
    else h = (rr - gg) / d + 4;
    h *= 60;
    if (h < 0) h += 360;
  }
  const s = max === 0 ? 0 : d / max;
  return { h, s, v: max };
}

/**
 * HSV to RGB
 */
function hsvToRgb(h: number, s: number, v: number): RGB {
  h = ((h % 360) + 360) % 360;
  const c = v * s;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = v - c;
  let r = 0;
  let g = 0;
  let b = 0;
  if (h < 60) {
    r = c; g = x; b = 0;
  } else if (h < 120) {
    r = x; g = c; b = 0;
  } else if (h < 180) {
    r = 0; g = c; b = x;
  } else if (h < 240) {
    r = 0; g = x; b = c;
  } else if (h < 300) {
    r = x; g = 0; b = c;
  } else {
    r = c; g = 0; b = x;
  }
  return {
    r: Math.round((r + m) * 255),
    g: Math.round((g + m) * 255),
    b: Math.round((b + m) * 255),
  };
}

/**
 * RGB to HSL
 */
function rgbToHsl(r: number, g: number, b: number): HSL {
  const rr = r / 255;
  const gg = g / 255;
  const bb = b / 255;
  const max = Math.max(rr, gg, bb);
  const min = Math.min(rr, gg, bb);
  const l = (max + min) / 2;
  const d = max - min;
  let h = 0;
  let s = 0;
  if (d !== 0) {
    s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
    if (max === rr) h = ((gg - bb) / d) % 6;
    else if (max === gg) h = (bb - rr) / d + 2;
    else h = (rr - gg) / d + 4;
    h *= 60;
    if (h < 0) h += 360;
  }
  return { h, s: s * 100, l: l * 100 };
}

/**
 * HSL to RGB
 */
function hslToRgb(h: number, s: number, l: number): RGB {
  h = ((h % 360) + 360) % 360;
  s = clamp(s, 0, 100) / 100;
  l = clamp(l, 0, 100) / 100;
  const c = (1 - Math.abs(2 * l - 1)) * s;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = l - c / 2;
  let r = 0;
  let g = 0;
  let b = 0;
  if (h < 60) {
    r = c; g = x; b = 0;
  } else if (h < 120) {
    r = x; g = c; b = 0;
  } else if (h < 180) {
    r = 0; g = c; b = x;
  } else if (h < 240) {
    r = 0; g = x; b = c;
  } else if (h < 300) {
    r = x; g = 0; b = c;
  } else {
    r = c; g = 0; b = x;
  }
  return {
    r: Math.round((r + m) * 255),
    g: Math.round((g + m) * 255),
    b: Math.round((b + m) * 255),
  };
}

/**
 * RGB to hex string
 */
function rgbToHex(r: number, g: number, b: number): string {
  const toHex = (n: number) => clamp(n, 0, 255).toString(16).padStart(2, "0");
  return `#${toHex(r)}${toHex(g)}${toHex(b)}`;
}

/**
 * Hex to RGB
 */
function hexToRgb(hex: string): RGB | null {
  const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(hex);
  if (!result) return null;
  return {
    r: parseInt(result[1]!, 16),
    g: parseInt(result[2]!, 16),
    b: parseInt(result[3]!, 16),
  };
}

/**
 * Hue stops for the color wheel
 */
const HUE_STOPS = Array.from({ length: 12 }, (_, i) => `hsl(${i * 30}, 100%, 50%)`).join(", ");

/**
 * HSV color wheel: hue = angle, saturation = radius, value shown as black overlay
 */
function ColorWheel({
  h,
  s,
  v,
  onHueSatChange,
}: {
  h: number;
  s: number;
  v: number;
  onHueSatChange: (hue: number, sat: number) => void;
}) {
  const ref = React.useRef<HTMLDivElement>(null);
  const dragging = React.useRef(false);

  const updateFromClient = (clientX: number, clientY: number) => {
    const el = ref.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const cx = rect.left + rect.width / 2;
    const cy = rect.top + rect.height / 2;
    const dx = clientX - cx;
    const dy = cy - clientY;
    const radius = Math.min(rect.width, rect.height) / 2;
    const dist = Math.hypot(dx, dy);
    const sat = Math.min(dist / radius, 1);
    let hue = Math.atan2(dx, dy) * (180 / Math.PI);
    if (hue < 0) hue += 360;
    onHueSatChange(hue, sat);
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.preventDefault();
    dragging.current = true;
    e.currentTarget.setPointerCapture(e.pointerId);
    updateFromClient(e.clientX, e.clientY);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (dragging.current) updateFromClient(e.clientX, e.clientY);
  };

  const handlePointerUp = () => {
    dragging.current = false;
  };

  const rad = (h * Math.PI) / 180;
  const handleX = 50 + Math.sin(rad) * s * 50;
  const handleY = 50 - Math.cos(rad) * s * 50;

  return (
    <div
      ref={ref}
      className="relative aspect-square w-full touch-none rounded-full select-none"
      style={{ cursor: "crosshair" }}
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={handlePointerUp}
    >
      <div
        className="pointer-events-none absolute inset-0 rounded-full"
        style={{ background: `conic-gradient(from 0deg, ${HUE_STOPS})` }}
      />
      <div
        className="pointer-events-none absolute inset-0 rounded-full"
        style={{
          background: "radial-gradient(circle, rgba(255,255,255,1) 0%, rgba(255,255,255,0) 100%)",
        }}
      />
      <div
        className="pointer-events-none absolute inset-0 rounded-full"
        style={{ backgroundColor: `rgba(0,0,0,${1 - v})` }}
      />
      <div
        className="pointer-events-none absolute h-3.5 w-3.5 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-white shadow-[0_0_0_1px_rgba(0,0,0,0.2),0_0.125rem_0.375rem_rgba(0,0,0,0.35)]"
        style={{ left: `${handleX}%`, top: `${handleY}%` }}
      />
    </div>
  );
}

/**
 * Horizontal slider with pointer drag support
 */
function ColorSlider({
  value,
  onChange,
  style,
  className,
  children,
}: {
  value: number;
  onChange: (ratio: number) => void;
  style?: React.CSSProperties;
  className?: string;
  children?: React.ReactNode;
}) {
  const ref = React.useRef<HTMLDivElement>(null);
  const dragging = React.useRef(false);

  const updateFromClient = (clientX: number) => {
    const el = ref.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    onChange(clamp((clientX - rect.left) / rect.width, 0, 1));
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.preventDefault();
    dragging.current = true;
    e.currentTarget.setPointerCapture(e.pointerId);
    updateFromClient(e.clientX);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (dragging.current) updateFromClient(e.clientX);
  };

  const handlePointerUp = () => {
    dragging.current = false;
  };

  return (
    <div
      ref={ref}
      className={cn("relative h-3 w-full touch-none cursor-pointer rounded-full select-none", className)}
      style={style}
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={handlePointerUp}
    >
      {children}
      <div
        className="pointer-events-none absolute top-1/2 h-4 w-4 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-white shadow-[0_0_0_1px_rgba(0,0,0,0.18),0_0.125rem_0.375rem_rgba(0,0,0,0.3)]"
        style={{ left: `${value * 100}%` }}
      />
    </div>
  );
}

/**
 * Checkerboard background used behind the alpha slider
 */
const CHECKERBOARD_STYLE: React.CSSProperties = {
  backgroundImage:
    "linear-gradient(45deg, rgba(0,0,0,0.14) 25%, transparent 25%), linear-gradient(45deg, transparent 75%, rgba(0,0,0,0.14) 75%), linear-gradient(45deg, transparent 75%, rgba(0,0,0,0.14) 75%), linear-gradient(45deg, rgba(0,0,0,0.14) 25%, rgba(0,0,0,0.14) 25%)",
  backgroundSize: "0.5rem 0.5rem",
  backgroundPosition: "0 0, 0 0, 0.25rem 0.25rem, 0.25rem 0.25rem",
};

export function ColorPicker({
  value,
  onChange,
  previewLabel = "预览",
  className,
}: ColorPickerProps) {
  const parsed = parseColor(value);

  const initialHsv = parsed ? rgbToHsv(parsed.r, parsed.g, parsed.b) : { h: 217, s: 0.76, v: 0.96 };
  const initialA = parsed?.a ?? 1;

  const [h, setH] = React.useState(initialHsv.h);
  const [s, setS] = React.useState(initialHsv.s);
  const [v, setV] = React.useState(initialHsv.v);
  const [a, setA] = React.useState(initialA);

  // Sync with external value changes
  React.useEffect(() => {
    const p = parseColor(value);
    if (p) {
      const hsv = rgbToHsv(p.r, p.g, p.b);
      setH(hsv.h);
      setS(hsv.s);
      setV(hsv.v);
      setA(p.a);
    }
  }, [value]);

  const rgb = hsvToRgb(h, s, v);
  const hsl = rgbToHsl(rgb.r, rgb.g, rgb.b);

  const commit = (next: HSV & { a: number }) => {
    setH(next.h);
    setS(next.s);
    setV(next.v);
    setA(next.a);
    const c = hsvToRgb(next.h, next.s, next.v);
    onChange(toRgba(c.r, c.g, c.b, next.a));
  };

  const handleWheelChange = (hue: number, sat: number) => {
    commit({ h: hue, s: sat, v, a });
  };

  const handlePresetClick = (presetValue: string) => {
    const p = parseColor(presetValue);
    if (p) {
      const hsv = rgbToHsv(p.r, p.g, p.b);
      commit({ h: hsv.h, s: hsv.s, v: hsv.v, a: p.a });
    }
  };

  const currentColor = toRgba(rgb.r, rgb.g, rgb.b, a);
  const previewStyle = {
    backgroundColor: `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0.1)`,
    color: `rgba(${Math.round(rgb.r * 0.6)}, ${Math.round(rgb.g * 0.6)}, ${Math.round(rgb.b * 0.6)}, 1)`,
    borderColor: `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0.2)`,
  };

  return (
    <Popover>
      <PopoverTrigger asChild>
        <button
          type="button"
          className={cn(
            "inline-flex h-(--control-h-md) items-center gap-2 rounded-(--neu-radius-md) border border-white/70 bg-white/74 px-3 text-sm text-foreground shadow-[inset_0_1px_0_rgba(255,255,255,0.8),0_8px_24px_rgba(15,23,42,0.04)] backdrop-blur-xl transition-[background,border-color,box-shadow,color,transform] duration-200 hover:bg-white/88 hover:shadow-[inset_0_1px_0_rgba(255,255,255,0.84),0_12px_28px_rgba(15,23,42,0.06)] focus-visible:border-ring/50 focus-visible:ring-4 focus-visible:ring-ring/40 outline-none dark:border-white/10 dark:bg-white/6 dark:hover:bg-white/8 dark:shadow-[inset_0_1px_0_rgba(255,255,255,0.06),0_10px_26px_rgba(0,0,0,0.28)]",
            className,
          )}
        >
          <span
            className="h-4 w-4 shrink-0 rounded-full border border-white/50 shadow-inner"
            style={{ backgroundColor: `rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, ${a})` }}
          />
          <span className="font-mono text-xs text-muted-foreground">
            {rgbToHex(rgb.r, rgb.g, rgb.b)}
          </span>
        </button>
      </PopoverTrigger>
      <PopoverContent align="start" sideOffset={8} className="w-80 p-3">
        <div className="flex w-full flex-col gap-3">
          {/* Color wheel */}
          <ColorWheel h={h} s={s} v={v} onHueSatChange={handleWheelChange} />

          {/* Value slider */}
          <div className="flex items-center gap-2">
            <span className="w-8 shrink-0 text-xs text-muted-foreground">明度</span>
            <ColorSlider
              value={v}
              onChange={(ratio) => commit({ h, s, v: ratio, a })}
              style={{
                background: `linear-gradient(to right, #000, rgb(${hsvToRgb(h, s, 1).r}, ${hsvToRgb(h, s, 1).g}, ${hsvToRgb(h, s, 1).b}))`,
              }}
            />
          </div>

          {/* Alpha slider */}
          <div className="flex items-center gap-2">
            <span className="w-8 shrink-0 text-xs text-muted-foreground">不透明</span>
            <ColorSlider
              value={a}
              onChange={(ratio) => commit({ h, s, v, a: ratio })}
              style={CHECKERBOARD_STYLE}
            >
              <div
                className="pointer-events-none absolute inset-0 rounded-full"
                style={{
                  background: `linear-gradient(to right, rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 0), rgba(${rgb.r}, ${rgb.g}, ${rgb.b}, 1))`,
                }}
              />
            </ColorSlider>
          </div>

          {/* Numeric inputs */}
          <Tabs defaultValue="rgb">
            <TabsList className="w-full">
              <TabsTrigger value="rgb">RGB</TabsTrigger>
              <TabsTrigger value="hsl">HSL</TabsTrigger>
              <TabsTrigger value="hex">HEX</TabsTrigger>
            </TabsList>

            <TabsContent value="rgb">
              <div className="grid grid-cols-4 gap-1.5 pt-2">
                <ChannelInput
                  label="R"
                  value={rgb.r}
                  min={0}
                  max={255}
                  onChange={(n) => {
                    const hsv = rgbToHsv(n, rgb.g, rgb.b);
                    commit({ h: hsv.h, s: hsv.s, v: hsv.v, a });
                  }}
                />
                <ChannelInput
                  label="G"
                  value={rgb.g}
                  min={0}
                  max={255}
                  onChange={(n) => {
                    const hsv = rgbToHsv(rgb.r, n, rgb.b);
                    commit({ h: hsv.h, s: hsv.s, v: hsv.v, a });
                  }}
                />
                <ChannelInput
                  label="B"
                  value={rgb.b}
                  min={0}
                  max={255}
                  onChange={(n) => {
                    const hsv = rgbToHsv(rgb.r, rgb.g, n);
                    commit({ h: hsv.h, s: hsv.s, v: hsv.v, a });
                  }}
                />
                <ChannelInput
                  label="A"
                  value={Math.round(a * 100)}
                  min={0}
                  max={100}
                  onChange={(n) => commit({ h, s, v, a: n / 100 })}
                />
              </div>
            </TabsContent>

            <TabsContent value="hsl">
              <div className="grid grid-cols-4 gap-1.5 pt-2">
                <ChannelInput
                  label="H"
                  value={Math.round(hsl.h)}
                  min={0}
                  max={360}
                  onChange={(n) => {
                    const c = hslToRgb(n, hsl.s, hsl.l);
                    const hsv = rgbToHsv(c.r, c.g, c.b);
                    commit({ h: hsv.h, s: hsv.s, v: hsv.v, a });
                  }}
                />
                <ChannelInput
                  label="S"
                  value={Math.round(hsl.s)}
                  min={0}
                  max={100}
                  onChange={(n) => {
                    const c = hslToRgb(hsl.h, n, hsl.l);
                    const hsv = rgbToHsv(c.r, c.g, c.b);
                    commit({ h: hsv.h, s: hsv.s, v: hsv.v, a });
                  }}
                />
                <ChannelInput
                  label="L"
                  value={Math.round(hsl.l)}
                  min={0}
                  max={100}
                  onChange={(n) => {
                    const c = hslToRgb(hsl.h, hsl.s, n);
                    const hsv = rgbToHsv(c.r, c.g, c.b);
                    commit({ h: hsv.h, s: hsv.s, v: hsv.v, a });
                  }}
                />
                <ChannelInput
                  label="A"
                  value={Math.round(a * 100)}
                  min={0}
                  max={100}
                  onChange={(n) => commit({ h, s, v, a: n / 100 })}
                />
              </div>
            </TabsContent>

            <TabsContent value="hex">
              <div className="flex items-center gap-1.5 pt-2">
                <span className="font-mono text-xs text-muted-foreground">#</span>
                <Input
                  type="text"
                  value={rgbToHex(rgb.r, rgb.g, rgb.b).slice(1)}
                  maxLength={6}
                  onChange={(e) => {
                    const parsed = hexToRgb(e.target.value);
                    if (parsed) {
                      const hsv = rgbToHsv(parsed.r, parsed.g, parsed.b);
                      commit({ h: hsv.h, s: hsv.s, v: hsv.v, a });
                    }
                  }}
                  className="h-(--control-h-sm) px-2 font-mono text-xs"
                />
                <span className="ml-auto shrink-0 text-xs text-muted-foreground">
                  {Math.round(a * 100)}%
                </span>
              </div>
            </TabsContent>
          </Tabs>

          {/* Preset colors */}
          <div className="flex flex-wrap gap-1.5">
            {PRESET_COLORS.map((preset) => {
              const p = parseColor(preset.value);
              return (
                <Tooltip key={preset.value}>
                  <TooltipTrigger asChild>
                    <button
                      type="button"
                      onClick={() => handlePresetClick(preset.value)}
                      className={cn(
                        "h-6 w-6 rounded-full border-2 transition-transform",
                        currentColor === preset.value
                          ? "scale-110 border-primary"
                          : "border-transparent hover:scale-110",
                      )}
                      style={{
                        backgroundColor: `rgb(${p?.r ?? 0}, ${p?.g ?? 0}, ${p?.b ?? 0})`,
                      }}
                    />
                  </TooltipTrigger>
                  <TooltipContent side="top" sideOffset={6}>
                    {preset.label}
                  </TooltipContent>
                </Tooltip>
              );
            })}
          </div>

          {/* Preview */}
          <div className="flex items-center gap-2">
            <Badge variant="outline" style={previewStyle}>
              {previewLabel}
            </Badge>
            <span className="text-xs font-mono text-muted-foreground">{currentColor}</span>
          </div>
        </div>
      </PopoverContent>
    </Popover>
  );
}

/**
 * Small labeled number input used for channel adjustments
 */
function ChannelInput({
  label,
  value,
  min,
  max,
  onChange,
}: {
  label: string;
  value: number;
  min: number;
  max: number;
  onChange: (value: number) => void;
}) {
  return (
    <div className="flex flex-col items-center gap-0.5">
      <span className="text-[0.625rem] text-muted-foreground">{label}</span>
      <Input
        type="number"
        min={min}
        max={max}
        value={value}
        onChange={(e) => {
          const raw = parseInt(e.target.value, 10);
          if (!Number.isNaN(raw)) onChange(clamp(raw, min, max));
        }}
        className="h-(--control-h-sm) w-full px-0 text-center [appearance:textfield] [&::-webkit-inner-spin-button]:appearance-none [&::-webkit-outer-spin-button]:appearance-none"
      />
    </div>
  );
}
