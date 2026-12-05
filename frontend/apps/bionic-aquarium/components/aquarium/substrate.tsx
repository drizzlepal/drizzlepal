"use client";

import { useMemo } from "react";
import * as THREE from "three";

import { TANK } from "@/lib/constants";
import type { Palette } from "@/lib/constants";
import { mulberry32 } from "@/lib/random";
import { loadTexture } from "@/lib/textures";

const SAND_TOP = -TANK.height / 2 + TANK.sand;

/** 用位置确定性噪声置换二十面体，得到无裂缝的粗糙岩石。 */
function makeRockGeometry(seed: number, detail = 4): THREE.IcosahedronGeometry {
  const g = new THREE.IcosahedronGeometry(0.6, detail);
  const pos = g.getAttribute("position") as THREE.BufferAttribute;
  const v = new THREE.Vector3();
  for (let i = 0; i < pos.count; i++) {
    v.fromBufferAttribute(pos, i);
    const n =
      0.8 +
      0.22 * Math.sin(v.x * 5.1 + seed) * Math.sin(v.y * 4.3 + seed * 1.7) * Math.sin(v.z * 4.7 + seed * 0.9);
    v.multiplyScalar(n);
    pos.setXYZ(i, v.x, v.y, v.z);
  }
  g.computeVertexNormals();
  return g;
}

interface Segment {
  mid: THREE.Vector3;
  quat: THREE.Quaternion;
  len: number;
  r1: number;
  r2: number;
}

/** 从 a 到 b 的锥台线段。 */
function segment(a: THREE.Vector3, b: THREE.Vector3, r1: number, r2: number): Segment {
  const dir = new THREE.Vector3().subVectors(b, a);
  const len = dir.length();
  const quat = new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 1, 0), dir.clone().normalize());
  const mid = new THREE.Vector3().addVectors(a, b).multiplyScalar(0.5);
  return { mid, quat, len, r1, r2 };
}

/** 递归生成分枝沉木。 */
function makeDriftwood(rand: () => number): Segment[] {
  const out: Segment[] = [];
  const grow = (start: THREE.Vector3, dir: THREE.Vector3, len: number, r: number, depth: number) => {
    const end = start.clone().addScaledVector(dir, len);
    out.push(segment(start, end, r, r * 0.7));
    if (depth <= 0) return;
    const branches = 2;
    for (let i = 0; i < branches; i++) {
      const nd = dir
        .clone()
        .add(new THREE.Vector3((rand() - 0.5) * 1.4, (rand() - 0.2) * 0.8, (rand() - 0.5) * 1.4))
        .normalize();
      grow(end, nd, len * (0.6 + rand() * 0.2), r * 0.6, depth - 1);
    }
  };
  const base = new THREE.Vector3((rand() - 0.5) * (TANK.width - 4), SAND_TOP + 0.1, (rand() - 0.5) * (TANK.depth - 4));
  grow(base, new THREE.Vector3((rand() - 0.5) * 0.4, 1, (rand() - 0.5) * 0.4).normalize(), 1.4 + rand() * 0.8, 0.16, 2);
  return out;
}

/** 底砂、岩石、沉木与散落卵石。 */
export function Substrate({ palette }: { palette: Palette }) {
  const rocks = useMemo(() => {
    const rand = mulberry32(21);
    return Array.from({ length: 9 }, (_, i) => {
      const s = 0.3 + rand() * 0.6;
      return {
        geometry: makeRockGeometry(i * 3.7 + 1),
        position: [
          (rand() - 0.5) * (TANK.width - 2),
          SAND_TOP + s * 0.3,
          (rand() - 0.5) * (TANK.depth - 2),
        ] as [number, number, number],
        scale: s,
        rotation: [rand() * Math.PI, rand() * Math.PI, rand() * Math.PI] as [number, number, number],
      };
    });
  }, []);

  const pebbles = useMemo(() => {
    const rand = mulberry32(55);
    const geo = makeRockGeometry(9.1, 2);
    return Array.from({ length: 46 }, () => {
      const s = 0.05 + rand() * 0.09;
      return {
        geometry: geo,
        position: [
          (rand() - 0.5) * (TANK.width - 1),
          SAND_TOP + s * 0.4,
          (rand() - 0.5) * (TANK.depth - 1),
        ] as [number, number, number],
        scale: s,
        rotation: [rand() * Math.PI, rand() * Math.PI, rand() * Math.PI] as [number, number, number],
      };
    });
  }, []);

  const driftwood = useMemo(() => {
    const rand = mulberry32(99);
    return makeDriftwood(rand);
  }, []);

  // 真实 PBR 贴图（CC0：Poly Haven 底砂/沉木，ambientCG 岩石）。
  const sandMap = useMemo(() => loadTexture("/textures/sand_diff.jpg", { srgb: true, repeat: [3, 3] }), []);
  const sandNor = useMemo(() => loadTexture("/textures/sand_nor.jpg", { repeat: [3, 3] }), []);
  const rockMap = useMemo(() => loadTexture("/textures/rock_diff.jpg", { srgb: true }), []);
  const rockNor = useMemo(() => loadTexture("/textures/rock_nor.jpg"), []);
  const woodMap = useMemo(() => loadTexture("/textures/wood_diff.jpg", { srgb: true, repeat: [1, 2] }), []);
  const woodNor = useMemo(() => loadTexture("/textures/wood_nor.jpg", { repeat: [1, 2] }), []);

  return (
    <group>
      {/* 底砂 */}
      <mesh position={[0, -TANK.height / 2 + TANK.sand / 2, 0]} receiveShadow>
        <boxGeometry args={[TANK.width - 0.4, TANK.sand, TANK.depth - 0.4]} />
        <meshStandardMaterial map={sandMap} normalMap={sandNor} color={palette.sand} roughness={0.95} metalness={0} />
      </mesh>

      {rocks.map((rock, i) => (
        <mesh key={`rock-${i}`} geometry={rock.geometry} position={rock.position} scale={rock.scale} rotation={rock.rotation} castShadow receiveShadow>
          <meshStandardMaterial map={rockMap} normalMap={rockNor} color="#dddddd" roughness={0.9} />
        </mesh>
      ))}

      {pebbles.map((p, i) => (
        <mesh key={`pebble-${i}`} geometry={p.geometry} position={p.position} scale={p.scale} rotation={p.rotation}>
          <meshStandardMaterial map={rockMap} normalMap={rockNor} color="#c8c8c8" roughness={0.95} />
        </mesh>
      ))}

      {driftwood.map((s, i) => (
        <mesh key={`wood-${i}`} position={s.mid} quaternion={s.quat} castShadow>
          <cylinderGeometry args={[s.r2, s.r1, s.len, 8]} />
          <meshStandardMaterial map={woodMap} normalMap={woodNor} roughness={0.9} />
        </mesh>
      ))}
    </group>
  );
}