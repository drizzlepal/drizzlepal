/** 尾鳍形态。 */
export type TailType = "forked" | "fan" | "double" | "round";

/** 体型母线类型。 */
export type BodyBuild = "fusiform" | "torpedo" | "disc" | "round" | "flat";

/** 程序化纹理描述（在 canvas 上绘制后作为 three 贴图）。 */
export interface TextureStyle {
  /** 主体色。 */
  base: string;
  /** 背部（上）颜色，默认由 base 压暗。 */
  top?: string;
  /** 腹部（下）颜色，默认由 base 提亮。 */
  belly?: string;
  /** 水平/垂直条纹。 */
  stripes?: {
    color: string;
    count: number;
    /** v = 沿体长的水平条纹；u = 垂直条纹。 */
    axis: "u" | "v";
    /** 相对纹理高度的宽度（0~1）。 */
    width: number;
    glow?: boolean;
  }[];
  /** 斑点。 */
  spots?: { color: string; count: number; size: number };
  /** 是否叠加鳞纹。 */
  scales?: boolean;
}

/** 仿生习性参数。 */
export interface Behavior {
  maxSpeed: number;
  minSpeed: number;
  /** 群游强度（对齐 + 聚合），0 独居 ~ 1 强群游。 */
  schooling: number;
  /** 分离（避免碰撞）强度。 */
  separation: number;
  /** 偏好水层，-1 贴底 ~ 1 近水面。 */
  depth: number;
  /** 水层容差（0~1），越大越分散。 */
  depthBand: number;
  /** 无目的游走的随机力度。 */
  wander: number;
  /** 摆尾速度。 */
  tailSpeed: number;
}

/** 一个鱼种。 */
export interface FishSpecies {
  id: string;
  name: string;
  /** 体型缩放（相对半径 0.5 的球体）：x 宽 / y 高 / z 长。 */
  shape: { sx: number; sy: number; sz: number };
  /** 体型母线类型。 */
  build: BodyBuild;
  tail: TailType;
  /** 尾鳍整体缩放。 */
  tailScale: number;
  /** 背鳍 / 臀鳍 / 胸鳍缩放。 */
  dorsal: number;
  anal: number;
  pectoral: number;
  /** 是否长须（鲶形）。 */
  whiskers?: boolean;
  /** 眼睛半径。 */
  eye: number;
  /** 整体体型。 */
  size: number;
  /** 可选：使用真实高模 GLB 鱼体（不填则用程序化高面数鱼体）。 */
  model?: string;
  texture: TextureStyle;
  behavior: Behavior;
}

/** 混养鱼种目录。 */
export const SPECIES: FishSpecies[] = [
  {
    id: "neon",
    name: "霓虹灯鱼",
    shape: { sx: 0.3, sy: 0.38, sz: 1.0 },
    build: "torpedo",
    tail: "forked",
    tailScale: 0.8,
    dorsal: 0.45,
    anal: 0.4,
    pectoral: 0.35,
    eye: 0.05,
    size: 0.5,
    texture: {
      base: "#2aa7c9",
      top: "#0b3d4d",
      belly: "#d8f6ff",
      stripes: [
        { color: "#8ff2ff", count: 1, axis: "v", width: 0.1, glow: true },
        { color: "#ff5a5a", count: 1, axis: "v", width: 0.08 },
      ],
    },
    behavior: {
      maxSpeed: 2.8,
      minSpeed: 1.3,
      schooling: 1,
      separation: 1.2,
      depth: 0.35,
      depthBand: 0.5,
      wander: 0.25,
      tailSpeed: 13,
    },
  },
  {
    id: "zebra",
    name: "斑马鱼",
    shape: { sx: 0.32, sy: 0.4, sz: 1.0 },
    build: "torpedo",
    tail: "forked",
    tailScale: 0.85,
    dorsal: 0.5,
    anal: 0.45,
    pectoral: 0.4,
    eye: 0.05,
    size: 0.52,
    texture: {
      base: "#cfe3ea",
      top: "#5b7f8f",
      belly: "#f2fbff",
      stripes: [{ color: "#1c3b52", count: 4, axis: "v", width: 0.07 }],
    },
    behavior: {
      maxSpeed: 3,
      minSpeed: 1.4,
      schooling: 1,
      separation: 1.15,
      depth: 0.5,
      depthBand: 0.45,
      wander: 0.3,
      tailSpeed: 14,
    },
  },
  {
    id: "guppy",
    name: "孔雀鱼",
    shape: { sx: 0.36, sy: 0.42, sz: 0.95 },
    build: "fusiform",
    tail: "fan",
    tailScale: 1.5,
    dorsal: 0.7,
    anal: 0.5,
    pectoral: 0.45,
    eye: 0.055,
    size: 0.55,
    texture: {
      base: "#f4a259",
      top: "#e76f51",
      belly: "#ffe8d6",
      spots: { color: "#2a9d8f", count: 14, size: 0.05 },
      scales: true,
    },
    behavior: {
      maxSpeed: 1.9,
      minSpeed: 0.7,
      schooling: 0.4,
      separation: 1,
      depth: 0.05,
      depthBand: 0.6,
      wander: 0.6,
      tailSpeed: 8,
    },
  },
  {
    id: "angel",
    name: "神仙鱼",
    shape: { sx: 0.2, sy: 0.95, sz: 0.85 },
    build: "disc",
    tail: "forked",
    tailScale: 0.9,
    dorsal: 1.7,
    anal: 1.7,
    pectoral: 0.5,
    eye: 0.06,
    size: 0.95,
    texture: {
      base: "#e9e4d8",
      top: "#b9b0a0",
      belly: "#fbf7ee",
      stripes: [{ color: "#3a3a3a", count: 3, axis: "u", width: 0.08 }],
      scales: true,
    },
    behavior: {
      maxSpeed: 1.4,
      minSpeed: 0.55,
      schooling: 0.15,
      separation: 1.1,
      depth: 0,
      depthBand: 0.5,
      wander: 0.5,
      tailSpeed: 5,
    },
  },
  {
    id: "goldfish",
    name: "金鱼",
    shape: { sx: 0.5, sy: 0.58, sz: 0.95 },
    build: "round",
    tail: "double",
    tailScale: 1.35,
    dorsal: 0.9,
    anal: 0.7,
    pectoral: 0.55,
    eye: 0.06,
    size: 0.85,
    texture: {
      base: "#ff8c42",
      top: "#e2571e",
      belly: "#ffd9a8",
      scales: true,
    },
    behavior: {
      maxSpeed: 1.35,
      minSpeed: 0.5,
      schooling: 0.2,
      separation: 1.15,
      depth: -0.2,
      depthBand: 0.55,
      wander: 0.6,
      tailSpeed: 5,
    },
  },
  {
    id: "cory",
    name: "咖啡鼠鱼",
    shape: { sx: 0.4, sy: 0.36, sz: 1.0 },
    build: "flat",
    tail: "round",
    tailScale: 0.7,
    dorsal: 0.85,
    anal: 0.5,
    pectoral: 0.5,
    whiskers: true,
    eye: 0.05,
    size: 0.72,
    texture: {
      base: "#6b5b4a",
      top: "#3f342a",
      belly: "#c9b79c",
      spots: { color: "#2a2118", count: 18, size: 0.04 },
    },
    behavior: {
      maxSpeed: 1.2,
      minSpeed: 0.3,
      schooling: 0.3,
      separation: 1,
      depth: -0.85,
      depthBand: 0.22,
      wander: 0.4,
      tailSpeed: 6,
    },
  },
  {
    id: "clown",
    name: "小丑鱼",
    shape: { sx: 0.4, sy: 0.5, sz: 1.0 },
    build: "fusiform",
    model: "/models/clownfish.glb",
    tail: "fan",
    tailScale: 1.0,
    dorsal: 0.8,
    anal: 0.6,
    pectoral: 0.5,
    eye: 0.06,
    size: 0.8,
    texture: {
      base: "#ff7a2f",
      top: "#e2571e",
      belly: "#ffd9a8",
    },
    behavior: {
      maxSpeed: 1.8,
      minSpeed: 0.7,
      schooling: 0.6,
      separation: 1.1,
      depth: 0.1,
      depthBand: 0.5,
      wander: 0.5,
      tailSpeed: 8,
    },
  },
];
export function speciesById(id: string): FishSpecies {
  return SPECIES.find((s) => s.id === id) ?? SPECIES[0]!;
}