import type { Vector3 } from "three";

import type { FishSpecies } from "@/lib/fish-species";

/** 一天中的光照时段，决定背景、光照与水体色调。 */
export type TimeOfDay = "day" | "dusk" | "night";

/** 生态浴缸的全局可调参数。 */
export interface AquariumConfig {
  /** 鱼群数量。 */
  fishCount: number;
  /** 是否显示水草。 */
  showPlants: boolean;
  /** 是否显示气泡。 */
  showBubbles: boolean;
  /** 是否显示水面光束。 */
  showRays: boolean;
  /** 水流强度，0 ~ 2。 */
  current: number;
  /** 光照时段。 */
  timeOfDay: TimeOfDay;
  /** 是否暂停模拟。 */
  paused: boolean;
  /** 每次自增触发一次投喂。 */
  feedSignal: number;
}

/** 鱼缸内部可游动的边界（含边距）。 */
export interface TankBounds {
  min: Vector3;
  max: Vector3;
}

/** 一颗下沉的饲料颗粒。 */
export interface Pellet {
  position: Vector3;
  velocity: Vector3;
  life: number;
}

/** 单条鱼的仿生运动状态。 */
export interface Boid {
  /** 所属鱼种（决定建模与习性）。 */
  species: FishSpecies;
  position: Vector3;
  velocity: Vector3;
  /** 尾鳍摆动相位。 */
  phase: number;
  /** 个体体型缩放。 */
  scale: number;
  /** 当前随机游走方向（单位向量）。 */
  wander: Vector3;
  /** 距下次随机转向的剩余秒数。 */
  wanderTimer: number;
  /** 个体速度偏好系数（0.85~1.15）。 */
  speedBias: number;
}