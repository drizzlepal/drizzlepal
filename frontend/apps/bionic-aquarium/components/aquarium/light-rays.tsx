"use client";

import { useFrame } from "@react-three/fiber";
import { useMemo, useRef } from "react";
import * as THREE from "three";

import { TANK } from "@/lib/constants";
import type { Palette } from "@/lib/constants";

const WATER_LINE = TANK.height / 2 - 0.5;

interface Shaft {
  x: number;
  z: number;
  height: number;
  top: number;
  bottom: number;
  phase: number;
}

/** 从水面射下的体积光束（叠加混合的开口圆锥）。 */
export function LightRays({
  palette,
  paused,
}: {
  palette: Palette;
  paused: boolean;
}) {
  const matRefs = useRef<(THREE.MeshBasicMaterial | null)[]>([]);

  const shafts = useMemo<Shaft[]>(() => {
    return Array.from({ length: 6 }, (_, i) => ({
      x: -TANK.width / 2 + 1.2 + i * (TANK.width - 2.4) / 5,
      z: (Math.random() - 0.5) * (TANK.depth - 2),
      height: 4.6 + Math.random() * 1.2,
      top: 0.12 + Math.random() * 0.1,
      bottom: 0.8 + Math.random() * 0.5,
      phase: Math.random() * Math.PI * 2,
    }));
  }, []);

  useFrame((state) => {
    if (paused) return;
    const t = state.clock.elapsedTime;
    for (let i = 0; i < shafts.length; i++) {
      const m = matRefs.current[i];
      if (!m) continue;
      m.opacity = 0.05 + (Math.sin(t * 0.6 + shafts[i]!.phase) + 1) * 0.02;
    }
  });

  return (
    <group>
      {shafts.map((s, i) => (
        <mesh
          key={i}
          position={[s.x, WATER_LINE - s.height / 2, s.z]}
          rotation={[0, 0, (Math.random() - 0.5) * 0.15]}
        >
          <cylinderGeometry args={[s.top, s.bottom, s.height, 20, 1, true]} />
          <meshBasicMaterial
            ref={(el) => {
              matRefs.current[i] = el;
            }}
            color={palette.ray}
            transparent
            opacity={0.06}
            blending={THREE.AdditiveBlending}
            depthWrite={false}
            side={THREE.DoubleSide}
          />
        </mesh>
      ))}
    </group>
  );
}