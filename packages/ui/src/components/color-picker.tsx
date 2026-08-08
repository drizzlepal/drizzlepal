import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Badge } from "@workspace/ui/components/badge";
import { Input } from "@workspace/ui/components/input";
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

/**
 * Parse rgba string to RGB values
 */
function parseRgba(
  rgba: string,
): { r: number; g: number; b: number; a: number } | null {
  const match = rgba.match(
    /^rgba\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*([\d.]+)\s*\)$/,
  );
  if (!match) return null;
  return {
    r: parseInt(match[1]!, 10),
    g: parseInt(match[2]!, 10),
    b: parseInt(match[3]!, 10),
    a: parseFloat(match[4]!),
  };
}

/**
 * Convert hex to rgba
 */
function hexToRgba(hex: string, alpha: number = 1): string {
  const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(hex);
  if (!result) {
    return `rgba(0, 0, 0, ${alpha})`;
  }
  const rStr = result[1];
  const gStr = result[2];
  const bStr = result[3];
  if (!rStr || !gStr || !bStr) {
    return `rgba(0, 0, 0, ${alpha})`;
  }
  const r = parseInt(rStr, 16);
  const g = parseInt(gStr, 16);
  const b = parseInt(bStr, 16);
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

/**
 * Convert RGB values to rgba string
 */
function toRgba(r: number, g: number, b: number, a: number): string {
  return `rgba(${r}, ${g}, ${b}, ${a})`;
}

/**
 * Convert rgba to hex
 */
function rgbaToHex(rgba: string): string {
  const parsed = parseRgba(rgba);
  if (!parsed) return "#000000";
  const toHex = (n: number) => n.toString(16).padStart(2, "0");
  return `#${toHex(parsed.r)}${toHex(parsed.g)}${toHex(parsed.b)}`;
}

/**
 * Clamp value to valid range
 */
function clamp(value: number, min: number, max: number): number {
  return Math.min(Math.max(value, min), max);
}

export function ColorPicker({
  value,
  onChange,
  previewLabel = "预览",
  className,
}: ColorPickerProps) {
  const parsed = parseRgba(value);

  const initialR = parsed?.r ?? 59;
  const initialG = parsed?.g ?? 130;
  const initialB = parsed?.b ?? 246;
  const initialA = parsed?.a ?? 1;

  const [r, setR] = React.useState(initialR);
  const [g, setG] = React.useState(initialG);
  const [b, setB] = React.useState(initialB);
  const [a, setA] = React.useState(initialA);

  // Sync with external value changes
  React.useEffect(() => {
    const parsed = parseRgba(value);
    if (parsed) {
      setR(parsed.r);
      setG(parsed.g);
      setB(parsed.b);
      setA(parsed.a);
    }
  }, [value]);

  const handleRChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const newValue = clamp(parseInt(e.target.value) || 0, 0, 255);
    setR(newValue);
    onChange(toRgba(newValue, g, b, a));
  };

  const handleGChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const newValue = clamp(parseInt(e.target.value) || 0, 0, 255);
    setG(newValue);
    onChange(toRgba(r, newValue, b, a));
  };

  const handleBChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const newValue = clamp(parseInt(e.target.value) || 0, 0, 255);
    setB(newValue);
    onChange(toRgba(r, g, newValue, a));
  };

  const handleAChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const newValue = clamp(parseFloat(e.target.value) || 0, 0, 1);
    setA(newValue);
    onChange(toRgba(r, g, b, newValue));
  };

  // Handle color picker input (any color)
  const handleColorPickerChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const hex = e.target.value;
    const newRgba = hexToRgba(hex, a);
    const newParsed = parseRgba(newRgba);
    if (newParsed) {
      setR(newParsed.r);
      setG(newParsed.g);
      setB(newParsed.b);
      onChange(newRgba);
    }
  };

  const handlePresetClick = (presetValue: string) => {
    const parsed = parseRgba(presetValue);
    if (parsed) {
      setR(parsed.r);
      setG(parsed.g);
      setB(parsed.b);
      setA(parsed.a);
      onChange(presetValue);
    }
  };

  const currentColor = toRgba(r, g, b, a);
  const previewStyle = {
    backgroundColor: `rgba(${r}, ${g}, ${b}, 0.1)`,
    color: `rgba(${Math.round(r * 0.6)}, ${Math.round(g * 0.6)}, ${Math.round(b * 0.6)}, 1)`,
    borderColor: `rgba(${r}, ${g}, ${b}, 0.2)`,
  };

  return (
    <div className={cn("space-y-3", className)}>
      {/* Color picker + Preset colors row */}
      <div className="flex items-center gap-3">
        {/* Native color picker */}
        <div className="relative">
          <input
            type="color"
            value={rgbaToHex(currentColor)}
            onChange={handleColorPickerChange}
            className="w-(--control-h-md) h-(--control-h-md) cursor-pointer rounded border border-input p-1"
          />
        </div>

        {/* Preset color circles */}
        <div className="flex gap-1">
          {PRESET_COLORS.map((preset) => (
            <Tooltip key={preset.value}>
              <TooltipTrigger asChild>
                <button
                  type="button"
                  onClick={() => handlePresetClick(preset.value)}
                  className={cn(
                    "w-7 h-7 rounded-full border-2 transition-all",
                    currentColor === preset.value
                      ? "border-primary scale-110"
                      : "border-transparent hover:scale-105",
                  )}
                  style={{
                    cursor: "pointer",
                    backgroundColor: `rgb(${parseRgba(preset.value)?.r ?? 0}, ${parseRgba(preset.value)?.g ?? 0}, ${parseRgba(preset.value)?.b ?? 0})`,
                  }}
                />
              </TooltipTrigger>
              <TooltipContent side="top" sideOffset={8}>
                {preset.label}
              </TooltipContent>
            </Tooltip>
          ))}
        </div>
      </div>

      {/* Custom RGBA inputs */}
      <div className="flex items-center gap-2">
        <div className="flex items-center gap-1">
          <span className="text-xs text-muted-foreground w-4">R</span>
          <Input
            type="number"
            min={0}
            max={255}
            value={r}
            onChange={handleRChange}
            className="w-16 h-(--control-h-sm) text-center"
          />
        </div>
        <div className="flex items-center gap-1">
          <span className="text-xs text-muted-foreground w-4">G</span>
          <Input
            type="number"
            min={0}
            max={255}
            value={g}
            onChange={handleGChange}
            className="w-16 h-(--control-h-sm) text-center"
          />
        </div>
        <div className="flex items-center gap-1">
          <span className="text-xs text-muted-foreground w-4">B</span>
          <Input
            type="number"
            min={0}
            max={255}
            value={b}
            onChange={handleBChange}
            className="w-16 h-(--control-h-sm) text-center"
          />
        </div>
        <div className="flex items-center gap-1">
          <span className="text-xs text-muted-foreground w-4">A</span>
          <Input
            type="number"
            min={0}
            max={1}
            step={0.1}
            value={a}
            onChange={handleAChange}
            className="w-16 h-(--control-h-sm) text-center"
          />
        </div>
      </div>

      {/* Preview */}
      <div className="flex items-center gap-2">
        <span className="text-sm text-muted-foreground">预览:</span>
        <Badge variant="outline" style={previewStyle}>
          {previewLabel}
        </Badge>
        <span className="text-xs text-muted-foreground font-mono">
          {currentColor}
        </span>
      </div>
    </div>
  );
}
