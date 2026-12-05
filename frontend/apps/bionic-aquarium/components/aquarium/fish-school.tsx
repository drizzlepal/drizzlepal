"use client";

import { useFrame } from "@react-three/fiber";
import { useEffect, useMemo, useRef } from "react";
import * as THREE from "three";

import { SPECIES } from "@/lib/fish-species";
import type { FishSpecies } from "@/lib/fish-species";
import { SWIM, TANK } from "@/lib/constants";
import type { Boid, Pellet } from "@/lib/types";

import { FishModel } from "./fish-model";

const MAX_PELLETS = 60;
const PERCEPTION = 2.2;
const SEPARATION = 1.05;
const MAX_FORCE = 3.2;
const SAND_TOP = -TANK.height / 2 + TANK.sand;
const Y_RANGE = SWIM.maxY - SWIM.minY;

const FORWARD = new THREE.Vector3(0, 0, 1);
/** 归一化 GLB 鱼体的宽/高（长度归一为 1 后）。 */
const GLB_BASE_W = 0.594;
const GLB_BASE_H = 0.577;

interface FishSchoolProps {
  count: number;
  current: number;
  paused: boolean;
  feedSignal: number;
}

function createBoid(species: FishSpecies): Boid {
  const beh = species.behavior;
  const span = (a: number, b: number) => a + Math.random() * (b - a);
  const prefY = SWIM.minY + ((beh.depth + 1) / 2) * Y_RANGE;
  const band = beh.depthBand * Y_RANGE * 0.5;
  const y = Math.min(SWIM.maxY, Math.max(SWIM.minY, prefY + (Math.random() - 0.5) * band * 2));
  return {
    species,
    position: new THREE.Vector3(span(SWIM.minX, SWIM.maxX), y, span(SWIM.minZ, SWIM.maxZ)),
    velocity: new THREE.Vector3(span(-1, 1), span(-0.3, 0.3), span(-1, 1)).normalize(),
    phase: Math.random() * Math.PI * 2,
    scale: species.size * span(0.85, 1.15),
  };
}

export function FishSchool({ count, current, paused, feedSignal }: FishSchoolProps) {
  const groupRefs = useRef<(THREE.Group | null)[]>([]);
  const pelletRefs = useRef<(THREE.Mesh | null)[]>([]);
  const pellets = useRef<Pellet[]>([]);
  const lastFeed = useRef(feedSignal);

  // 按鱼种轮流分配，形成混养群落；数量变化时重建。
  const boids = useMemo(
    () => Array.from({ length: count }, (_, i) => createBoid(SPECIES[i % SPECIES.length]!)),
    [count],
  );

  const scratch = useMemo(
    () => ({
      acc: new THREE.Vector3(),
      sep: new THREE.Vector3(),
      ali: new THREE.Vector3(),
      coh: new THREE.Vector3(),
      diff: new THREE.Vector3(),
      dir: new THREE.Vector3(),
      food: new THREE.Vector3(),
    }),
    [],
  );

  // 投喂：生成一批下沉的饲料颗粒。
  useEffect(() => {
    if (feedSignal === lastFeed.current) return;
    lastFeed.current = feedSignal;
    for (let i = 0; i < 16; i++) {
      pellets.current.push({
        position: new THREE.Vector3(
          (Math.random() - 0.5) * 4,
          SWIM.maxY - 0.3,
          (Math.random() - 0.5) * 3,
        ),
        velocity: new THREE.Vector3(
          (Math.random() - 0.5) * 0.3,
          -0.4,
          (Math.random() - 0.5) * 0.3,
        ),
        life: 1,
      });
    }
    if (pellets.current.length > MAX_PELLETS) {
      pellets.current.splice(0, pellets.current.length - MAX_PELLETS);
    }
  }, [feedSignal]);

  useFrame((state, delta) => {
    const dt = Math.min(delta, 0.05);
    const t = state.clock.elapsedTime;
    const { acc, sep, ali, coh, diff, dir, food } = scratch;

    if (!paused) {
      // ---- 饲料下沉 ----
      const alive: Pellet[] = [];
      for (const p of pellets.current) {
        p.velocity.y -= 0.15 * dt;
        p.velocity.x += Math.sin(t * 2 + p.position.z) * 0.05 * dt;
        p.position.addScaledVector(p.velocity, dt);
        p.life -= dt * 0.04;
        if (p.position.y > SAND_TOP + 0.1 && p.life > 0) alive.push(p);
      }
      pellets.current = alive;

      // ---- 鱼群 boids（按鱼种习性） ----
      for (let i = 0; i < boids.length; i++) {
        const b = boids[i]!;
        const beh = b.species.behavior;
        acc.set(0, 0, 0);
        sep.set(0, 0, 0);
        ali.set(0, 0, 0);
        coh.set(0, 0, 0);
        let nSep = 0;
        let nAli = 0;

        for (let j = 0; j < boids.length; j++) {
          if (j === i) continue;
          const o = boids[j]!;
          diff.subVectors(b.position, o.position);
          const d = diff.length();
          if (d < PERCEPTION && d > 0.0001) {
            ali.add(o.velocity);
            coh.add(o.position);
            nAli++;
            if (d < SEPARATION) {
              sep.add(diff.divideScalar(d * d));
              nSep++;
            }
          }
        }

        if (nAli > 0) {
          ali.divideScalar(nAli).sub(b.velocity).multiplyScalar(0.6 * beh.schooling);
          coh.divideScalar(nAli).sub(b.position).multiplyScalar(0.4 * beh.schooling);
          acc.add(ali).add(coh);
        }
        if (nSep > 0) {
          sep.divideScalar(nSep).multiplyScalar(1.6 * beh.separation);
          acc.add(sep);
        }

        // 偏好水层
        const prefY = SWIM.minY + ((beh.depth + 1) / 2) * Y_RANGE;
        acc.y += (prefY - b.position.y) * 0.8;

        // 无目的游走
        acc.x += Math.sin(t * 0.7 + b.phase) * beh.wander;
        acc.y += Math.sin(t * 0.9 + b.phase * 1.3) * beh.wander * 0.6;
        acc.z += Math.cos(t * 0.6 + b.phase) * beh.wander;

        // 水流：沿 +x 的缓慢漂移
        acc.x += current * 0.25;

        // 追食：寻找最近的饲料
        let nearest: Pellet | null = null;
        let nd = 3.6;
        for (const p of pellets.current) {
          const d = p.position.distanceTo(b.position);
          if (d < nd) {
            nd = d;
            nearest = p;
          }
        }
        if (nearest) {
          food.subVectors(nearest.position, b.position).normalize();
          acc.addScaledVector(food, 2.4);
        }

        // 边界回避
        if (b.position.x < SWIM.minX) acc.x += (SWIM.minX - b.position.x) * 2.5;
        if (b.position.x > SWIM.maxX) acc.x -= (b.position.x - SWIM.maxX) * 2.5;
        if (b.position.y < SWIM.minY) acc.y += (SWIM.minY - b.position.y) * 2.5;
        if (b.position.y > SWIM.maxY) acc.y -= (b.position.y - SWIM.maxY) * 2.5;
        if (b.position.z < SWIM.minZ) acc.z += (SWIM.minZ - b.position.z) * 2.5;
        if (b.position.z > SWIM.maxZ) acc.z -= (b.position.z - SWIM.maxZ) * 2.5;

        // 限速
        if (acc.length() > MAX_FORCE) acc.setLength(MAX_FORCE);
        b.velocity.addScaledVector(acc, dt);

        const speed = b.velocity.length();
        if (speed > beh.maxSpeed) b.velocity.setLength(beh.maxSpeed);
        else if (speed < beh.minSpeed) b.velocity.setLength(beh.minSpeed);

        b.position.addScaledVector(b.velocity, dt);
      }
    }

    // ---- 应用变换 ----
    for (let i = 0; i < boids.length; i++) {
      const b = boids[i]!;
      const g = groupRefs.current[i];
      if (g) {
        g.position.copy(b.position);
        dir.copy(b.velocity).normalize();
        g.quaternion.setFromUnitVectors(FORWARD, dir);
      }
    }

    // ---- 饲料渲染 ----
    for (let k = 0; k < MAX_PELLETS; k++) {
      const mesh = pelletRefs.current[k];
      if (!mesh) continue;
      const p = pellets.current[k];
      if (p) {
        mesh.visible = true;
        mesh.position.copy(p.position);
        mesh.scale.setScalar(0.06 + p.life * 0.04);
      } else {
        mesh.visible = false;
      }
    }
  });

  return (
    <group>
      {boids.map((b, i) => {
        const sc = b.species.shape;
        const scale: [number, number, number] = [
          (sc.sx / GLB_BASE_W) * b.scale,
          (sc.sy / GLB_BASE_H) * b.scale,
          sc.sz * b.scale,
        ];
        return (
          <group
            key={`${b.species.id}-${i}`}
            ref={(el) => {
              groupRefs.current[i] = el;
            }}
            scale={scale}
          >
            <FishModel species={b.species} />
          </group>
        );
      })}

      {Array.from({ length: MAX_PELLETS }).map((_, k) => (
        <mesh
          key={`pellet-${k}`}
          ref={(el) => {
            pelletRefs.current[k] = el;
          }}
          visible={false}
        >
          <sphereGeometry args={[1, 8, 8]} />
          <meshStandardMaterial color="#c98a3c" roughness={0.8} emissive="#3a2410" />
        </mesh>
      ))}
    </group>
  );
}