"use client";

import { useGLTF } from "@react-three/drei";
import { useFrame } from "@react-three/fiber";
import { useMemo } from "react";
import * as THREE from "three";

import type { FishSpecies } from "@/lib/fish-species";

/** CC0 高模鱼体（Grab3D Clownfish，约 51.7 万三角面，自带 PBR 贴图）。 */
const MODEL_URL = "/models/clownfish.glb";
/** 模型沿 Z 的长度（用于归一化与波动着色器）。 */
const MODEL_LENGTH = 0.11;

/** 使用真实高模 GLB 鱼体，按鱼种归一化、着色与顶点波动游动。 */
export function FishModelGLB({ species }: { species: FishSpecies }) {
  const { scene } = useGLTF(MODEL_URL);

  const tint = useMemo(
    () => new THREE.Color(species.texture.base).lerp(new THREE.Color("#ffffff"), 0.35),
    [species],
  );
  const undulate = useMemo(() => ({ uTime: { value: 0 } }), []);

  const model = useMemo(() => {
    const clone = scene.clone(true);

    const box = new THREE.Box3().setFromObject(clone);
    const size = box.getSize(new THREE.Vector3());
    const center = box.getCenter(new THREE.Vector3());
    const s = 1 / (size.z || 1);
    clone.scale.setScalar(s);
    clone.position.set(-center.x * s, -center.y * s, -center.z * s);

    clone.traverse((o) => {
      const mesh = o as THREE.Mesh;
      if (!mesh.isMesh) return;
      mesh.castShadow = true;

      const source = mesh.material as THREE.MeshStandardMaterial;
      const mat = source.clone();
      // 保留模型自带 PBR 贴图（UV 完全匹配），仅按鱼种整体着色。
      mat.color.copy(tint);
      mat.roughness = 0.45;
      mat.metalness = 0.05;

      mat.onBeforeCompile = (shader) => {
        shader.uniforms.uTime = undulate.uTime;
        shader.vertexShader =
          "uniform float uTime;\n" +
          shader.vertexShader.replace(
            "#include <begin_vertex>",
            `#include <begin_vertex>
             float nz = position.z / ${MODEL_LENGTH.toFixed(3)};
             float tailW = clamp(0.5 - nz, 0.0, 1.0);
             transformed.x += sin(nz * 3.2 + uTime * 7.0) * 0.004 * tailW;`,
          );
      };
      mesh.material = mat;
    });

    return clone;
  }, [scene, tint, undulate]);

  useFrame((state) => {
    undulate.uTime.value = state.clock.elapsedTime;
  });

  return <primitive object={model} />;
}