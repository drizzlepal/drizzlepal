"use client";

import { useFrame } from "@react-three/fiber";
import { useMemo, useRef } from "react";
import * as THREE from "three";

import { TANK } from "@/lib/constants";
import { mulberry32 } from "@/lib/random";
import { loadTexture } from "@/lib/textures";

const SAND_TOP = -TANK.height / 2 + TANK.sand;
const GREENS = ["#2f8f5b", "#3fae6d", "#57c785", "#1f6f4a", "#46b06a"];

interface Blade {
  x: number;
  z: number;
  height: number;
  width: number;
  phase: number;
  color: string;
  lean: number;
}

let bladeGeometry: THREE.PlaneGeometry | null = null;
/** 单位叶片：沿 Y 向上、顶端收窄并带 S 形弯曲的带面。 */
function getBladeGeometry(): THREE.PlaneGeometry {
  if (!bladeGeometry) {
    const g = new THREE.PlaneGeometry(1, 1, 1, 10);
    const pos = g.getAttribute("position") as THREE.BufferAttribute;
    for (let i = 0; i < pos.count; i++) {
      const x = pos.getX(i);
      const y = pos.getY(i) + 0.5;
      pos.setX(i, x * (1 - 0.65 * y));
      pos.setZ(i, Math.sin(y * Math.PI * 0.9) * 0.18);
    }
    g.computeVertexNormals();
    bladeGeometry = g;
  }
  return bladeGeometry;
}

let leafGeometry: THREE.ShapeGeometry | null = null;
function getLeafGeometry(): THREE.ShapeGeometry {
  if (!leafGeometry) {
    const s = new THREE.Shape();
    s.moveTo(0, 0);
    s.quadraticCurveTo(0.5, 0.4, 0, 1);
    s.quadraticCurveTo(-0.5, 0.4, 0, 0);
    leafGeometry = new THREE.ShapeGeometry(s, 16);
  }
  return leafGeometry;
}

/** 随水流摆动的草叶 + 阔叶水草。 */
export function Plants({ current, paused }: { current: number; paused: boolean }) {
  const bladeRefs = useRef<(THREE.Group | null)[]>([]);
  const leafRefs = useRef<(THREE.Group | null)[]>([]);

  const blades = useMemo(() => {
    const rand = mulberry32(7);
    const list: Blade[] = [];
    for (let c = 0; c < 12; c++) {
      const cx = (rand() - 0.5) * (TANK.width - 2.5);
      const cz = (rand() - 0.5) * (TANK.depth - 2.5);
      const per = 4 + Math.floor(rand() * 5);
      for (let b = 0; b < per; b++) {
        list.push({
          x: cx + (rand() - 0.5) * 0.9,
          z: cz + (rand() - 0.5) * 0.9,
          height: 1.0 + rand() * 2.2,
          width: 0.1 + rand() * 0.12,
          phase: rand() * Math.PI * 2,
          color: GREENS[Math.floor(rand() * GREENS.length)]!,
          lean: (rand() - 0.5) * 0.3,
        });
      }
    }
    return list;
  }, []);

  const leaves = useMemo(() => {
    const rand = mulberry32(31);
    const list: { x: number; z: number; size: number; rotY: number; tilt: number; phase: number; color: string }[] = [];
    for (let c = 0; c < 5; c++) {
      const cx = (rand() - 0.5) * (TANK.width - 3);
      const cz = (rand() - 0.5) * (TANK.depth - 3);
      const per = 3 + Math.floor(rand() * 3);
      for (let b = 0; b < per; b++) {
        list.push({
          x: cx + (rand() - 0.5) * 0.6,
          z: cz + (rand() - 0.5) * 0.6,
          size: 0.7 + rand() * 0.8,
          rotY: rand() * Math.PI * 2,
          tilt: 0.5 + rand() * 0.6,
          phase: rand() * Math.PI * 2,
          color: GREENS[Math.floor(rand() * GREENS.length)]!,
        });
      }
    }
    return list;
  }, []);

  const bGeo = useMemo(() => getBladeGeometry(), []);
  const lGeo = useMemo(() => getLeafGeometry(), []);
  const grassMap = useMemo(() => loadTexture("/textures/grass_diff.jpg", { srgb: true, repeat: [1, 2] }), []);
  const grassNor = useMemo(() => loadTexture("/textures/grass_nor.jpg", { repeat: [1, 2] }), []);
  const flow = 0.35 + current * 0.65;

  useFrame((state) => {
    if (paused) return;
    const t = state.clock.elapsedTime;
    for (let i = 0; i < blades.length; i++) {
      const g = bladeRefs.current[i];
      if (!g) continue;
      const b = blades[i]!;
      g.rotation.x = b.lean + Math.sin(t * 1.3 + b.phase) * 0.16 * flow;
      g.rotation.z = Math.cos(t * 1.1 + b.phase) * 0.13 * flow;
    }
    for (let i = 0; i < leaves.length; i++) {
      const g = leafRefs.current[i];
      if (!g) continue;
      const l = leaves[i]!;
      g.rotation.z = Math.sin(t * 0.9 + l.phase) * 0.1 * flow;
      g.rotation.x = l.tilt + Math.cos(t * 0.8 + l.phase) * 0.08 * flow;
    }
  });

  return (
    <group>
      {blades.map((b, i) => (
        <group key={`b-${i}`} position={[b.x, SAND_TOP, b.z]} ref={(el) => { bladeRefs.current[i] = el; }}>
          <mesh geometry={bGeo} position={[0, b.height / 2, 0]} scale={[b.width, b.height, b.height]}>
            <meshStandardMaterial map={grassMap} normalMap={grassNor} color={b.color} roughness={0.7} side={THREE.DoubleSide} />
          </mesh>
        </group>
      ))}

      {leaves.map((l, i) => (
        <group key={`l-${i}`} position={[l.x, SAND_TOP, l.z]} rotation={[l.tilt, l.rotY, 0]} ref={(el) => { leafRefs.current[i] = el; }}>
          <mesh geometry={lGeo} position={[0, l.size * 0.5, 0]} scale={[l.size, l.size, l.size]}>
            <meshStandardMaterial map={grassMap} normalMap={grassNor} color={l.color} roughness={0.65} side={THREE.DoubleSide} />
          </mesh>
        </group>
      ))}
    </group>
  );
}