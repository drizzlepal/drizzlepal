"use client";

import { Edges } from "@react-three/drei";
import { useFrame } from "@react-three/fiber";
import { useMemo, useRef } from "react";
import * as THREE from "three";

import { TANK } from "@/lib/constants";
import type { Palette } from "@/lib/constants";

const WATER_LINE = TANK.height / 2 - 0.45;

/** 玻璃缸体 + 水体 + 动态水面。 */
export function Tank({ palette }: { palette: Palette }) {
  return (
    <group>
      {/* 水体：只渲染内壁，从内部为鱼群/水草染上水色 */}
      <mesh position={[0, -0.225, 0]}>
        <boxGeometry
          args={[TANK.width - 0.3, TANK.height - TANK.sand - 0.5, TANK.depth - 0.3]}
        />
        <meshStandardMaterial
          color={palette.water}
          transparent
          opacity={0.28}
          roughness={0.4}
          metalness={0}
          side={THREE.BackSide}
          depthWrite={false}
        />
      </mesh>

      {/* 水面 */}
      <WaterSurface palette={palette} />

      {/* 玻璃：透明外壳 + 高光边 */}
      <mesh>
        <boxGeometry args={[TANK.width, TANK.height, TANK.depth]} />
        <meshPhysicalMaterial
          color="#d6f0ff"
          transparent
          opacity={0.12}
          roughness={0.03}
          metalness={0}
          clearcoat={1}
          clearcoatRoughness={0.08}
          side={THREE.DoubleSide}
          depthWrite={false}
        />
        <Edges threshold={20} color="#bfe9ff" />
      </mesh>
    </group>
  );
}

function WaterSurface({ palette }: { palette: Palette }) {
  const geometry = useMemo(
    () => new THREE.PlaneGeometry(TANK.width - 0.5, TANK.depth - 0.5, 48, 48),
    [],
  );
  const base = useMemo(() => {
    const attr = geometry.getAttribute("position") as THREE.BufferAttribute;
    return Float32Array.from(attr.array as ArrayLike<number>);
  }, [geometry]);
  const matRef = useRef<THREE.MeshStandardMaterial>(null);

  useFrame((state) => {
    const t = state.clock.elapsedTime;
    const pos = geometry.getAttribute("position") as THREE.BufferAttribute;
    for (let i = 0; i < pos.count; i++) {
      const x = base[i * 3]!;
      const y = base[i * 3 + 1]!;
      const wave =
        Math.sin(x * 1.5 + t * 1.6) * 0.06 +
        Math.cos(y * 1.8 + t * 1.1) * 0.06;
      pos.setZ(i, wave);
    }
    pos.needsUpdate = true;
    geometry.computeVertexNormals();
    if (matRef.current) {
      matRef.current.opacity = 0.3 + Math.sin(t * 0.8) * 0.05;
    }
  });

  return (
    <mesh
      geometry={geometry}
      rotation={[-Math.PI / 2, 0, 0]}
      position={[0, WATER_LINE, 0]}
    >
      <meshStandardMaterial
        ref={matRef}
        color={palette.ray}
        transparent
        opacity={0.32}
        roughness={0.15}
        metalness={0.1}
        side={THREE.DoubleSide}
        depthWrite={false}
      />
    </mesh>
  );
}