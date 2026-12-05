import type { TimeOfDay } from "@/lib/types";

/** 鱼缸玻璃内壁半尺寸（x 宽 / y 高 / z 深）。 */
export const TANK = {
  width: 10,
  height: 6,
  depth: 6,
  /** 底砂厚度。 */
  sand: 0.7,
} as const;

/** 鱼群可游动的内边界（相对鱼缸中心）。 */
export const SWIM = {
  minX: -TANK.width / 2 + 0.9,
  maxX: TANK.width / 2 - 0.9,
  minY: -TANK.height / 2 + TANK.sand + 0.6,
  maxY: TANK.height / 2 - 0.9,
  minZ: -TANK.depth / 2 + 0.9,
  maxZ: TANK.depth / 2 - 0.9,
} as const;

export interface Palette {
  background: string;
  fog: string;
  sun: string;
  sunIntensity: number;
  ambient: number;
  water: string;
  sand: string;
  ray: string;
}

/** 不同时段对应的场景调色板。 */
export const PALETTES: Record<TimeOfDay, Palette> = {
  day: {
    background: "#bfe6ff",
    fog: "#a9d8f5",
    sun: "#fff6e0",
    sunIntensity: 2.4,
    ambient: 0.9,
    water: "#2f9fd0",
    sand: "#e7d3a8",
    ray: "#eaf7ff",
  },
  dusk: {
    background: "#f6b48a",
    fog: "#e79a6f",
    sun: "#ffb26b",
    sunIntensity: 2.0,
    ambient: 0.7,
    water: "#c76b8a",
    sand: "#d8b184",
    ray: "#ffd9a0",
  },
  night: {
    background: "#0a1430",
    fog: "#0a1430",
    sun: "#6f8bff",
    sunIntensity: 0.8,
    ambient: 0.35,
    water: "#123a6b",
    sand: "#5c5470",
    ray: "#8fb4ff",
  },
};