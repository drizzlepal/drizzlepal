"use client";

import type { FishSpecies } from "@/lib/fish-species";

import { FishModelGLB } from "./fish-model-glb";

/** 所有鱼种统一使用真实高模 GLB 鱼体（按鱼种做体型/着色区分）。 */
export function FishModel({ species }: { species: FishSpecies }) {
  return <FishModelGLB species={species} />;
}