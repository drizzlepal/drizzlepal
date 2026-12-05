"use client";

import { useFrame } from "@react-three/fiber";
import { useMemo, useRef } from "react";
import * as THREE from "three";

import { TANK } from "@/lib/constants";

const COUNT = 70;
const SAND_TOP = -TANK.height / 2 + TANK.sand;
const WATER_LINE = TANK.height / 2 - 0.5;

interface Bubble {
  baseX: number;
  baseZ: number;
  y: number;
  speed: number;
  phase: number;
  size: number;
}

/** 从缸底冒起的气泡（InstancedMesh）。 */
export function Bubbles({ paused }: { paused: boolean }) {
  const meshRef = useRef<THREE.InstancedMesh>(null);
  const dummy = useMemo(() => new THREE.Object3D(), []);

  const bubbles = useMemo<Bubble[]>(() => {
    return Array.from({ length: COUNT }, () => spawn(true));
  }, []);

  useFrame((state, delta) => {
    const mesh = meshRef.current;
    if (!mesh) return;
    const dt = Math.min(delta, 0.05);
    const t = state.clock.elapsedTime;

    for (let i = 0; i < COUNT; i++) {
      const b = bubbles[i]!;
      if (!paused) {
        b.y += b.speed * dt;
        if (b.y > WATER_LINE) {
          Object.assign(b, spawn(false));
        }
      }
      const wobble = Math.sin(t * 2 + b.phase) * 0.16;
      dummy.position.set(b.baseX + wobble, b.y, b.baseZ);
      dummy.scale.setScalar(b.size);
      dummy.updateMatrix();
      mesh.setMatrixAt(i, dummy.matrix);
    }
    mesh.instanceMatrix.needsUpdate = true;
  });

  return (
    <instancedMesh ref={meshRef} args={[undefined, undefined, COUNT]}>
      <sphereGeometry args={[1, 10, 10]} />
      <meshStandardMaterial
        color="#e6f7ff"
        transparent
        opacity={0.35}
        roughness={0.1}
        metalness={0.1}
      />
    </instancedMesh>
  );
}

function spawn(initial: boolean): Bubble {
  const spread = TANK.width / 2 - 1.5;
  return {
    baseX: (Math.random() - 0.5) * spread,
    baseZ: (Math.random() - 0.5) * (TANK.depth / 2 - 1.5),
    y: initial ? SAND_TOP + Math.random() * (WATER_LINE - SAND_TOP) : SAND_TOP + 0.2,
    speed: 0.5 + Math.random() * 0.9,
    phase: Math.random() * Math.PI * 2,
    size: 0.03 + Math.random() * 0.06,
  };
}