"use client";

import { useFrame } from "@react-three/fiber";
import { useMemo, useRef } from "react";
import * as THREE from "three";

import { TANK } from "@/lib/constants";

const COUNT = 160;
const BOUND_X = TANK.width / 2 - 0.6;
const BOUND_Y = TANK.height / 2 - 0.6;
const BOUND_Z = TANK.depth / 2 - 0.6;

interface Mote {
  x: number;
  y: number;
  z: number;
  speed: number;
  phase: number;
  size: number;
}

/** 水中悬浮微粒/碎屑，缓慢漂浮，营造水体通透的层次感。 */
export function Particles({ paused }: { paused: boolean }) {
  const meshRef = useRef<THREE.InstancedMesh>(null);
  const dummy = useMemo(() => new THREE.Object3D(), []);
  const motes = useMemo<Mote[]>(
    () =>
      Array.from({ length: COUNT }, () => ({
        x: (Math.random() - 0.5) * BOUND_X * 2,
        y: (Math.random() - 0.5) * BOUND_Y * 2,
        z: (Math.random() - 0.5) * BOUND_Z * 2,
        speed: 0.05 + Math.random() * 0.12,
        phase: Math.random() * Math.PI * 2,
        size: 0.01 + Math.random() * 0.02,
      })),
    [],
  );

  useFrame((state, delta) => {
    const mesh = meshRef.current;
    if (!mesh) return;
    const dt = Math.min(delta, 0.05);
    const t = state.clock.elapsedTime;
    for (let i = 0; i < COUNT; i++) {
      const m = motes[i]!;
      if (!paused) {
        m.y += m.speed * dt;
        m.x += Math.sin(t * 0.3 + m.phase) * 0.05 * dt;
        if (m.y > BOUND_Y) m.y = -BOUND_Y;
      }
      dummy.position.set(m.x, m.y, m.z);
      dummy.scale.setScalar(m.size);
      dummy.updateMatrix();
      mesh.setMatrixAt(i, dummy.matrix);
    }
    mesh.instanceMatrix.needsUpdate = true;
  });

  return (
    <instancedMesh ref={meshRef} args={[undefined, undefined, COUNT]}>
      <sphereGeometry args={[1, 6, 6]} />
      <meshBasicMaterial color="#eaf7ff" transparent opacity={0.35} depthWrite={false} />
    </instancedMesh>
  );
}