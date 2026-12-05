"use client";

import { OrbitControls } from "@react-three/drei";
import { Canvas } from "@react-three/fiber";
import { Suspense } from "react";

import { PALETTES } from "@/lib/constants";
import type { Palette } from "@/lib/constants";
import type { AquariumConfig } from "@/lib/types";

import { Bubbles } from "./bubbles";
import { FishSchool } from "./fish-school";
import { LightRays } from "./light-rays";
import { Particles } from "./particles";
import { Plants } from "./plants";
import { Substrate } from "./substrate";
import { Tank } from "./tank";

export default function AquariumCanvas({ config }: { config: AquariumConfig }) {
  const palette = PALETTES[config.timeOfDay];

  return (
    <Canvas
      shadows
      dpr={[1, 2]}
      camera={{ position: [0, 1.4, 12], fov: 45 }}
      gl={{ antialias: true }}
    >
      <color attach="background" args={[palette.background]} />
      <fog attach="fog" args={[palette.fog, 20, 46]} />

      <Lights palette={palette} />

      <Substrate palette={palette} />

      {config.showPlants && (
        <Plants current={config.current} paused={config.paused} />
      )}

      <Suspense fallback={null}>
        <FishSchool
          count={config.fishCount}
          current={config.current}
          paused={config.paused}
          feedSignal={config.feedSignal}
        />
      </Suspense>

      {config.showBubbles && <Bubbles paused={config.paused} />}
      <Particles paused={config.paused} />
      {config.showRays && (
        <LightRays palette={palette} paused={config.paused} />
      )}

      <Tank palette={palette} />

      <OrbitControls
        enablePan={false}
        minDistance={8}
        maxDistance={24}
        maxPolarAngle={Math.PI * 0.52}
        minPolarAngle={Math.PI * 0.12}
        enableDamping
        dampingFactor={0.08}
        target={[0, 0, 0]}
      />
    </Canvas>
  );
}

function Lights({ palette }: { palette: Palette }) {
  return (
    <>
      <ambientLight intensity={palette.ambient} />
      <hemisphereLight args={[palette.ray, palette.sand, 0.55]} />
      <directionalLight
        position={[6, 11, 7]}
        intensity={palette.sunIntensity}
        color={palette.sun}
        castShadow
        shadow-mapSize-width={1024}
        shadow-mapSize-height={1024}
        shadow-camera-left={-9}
        shadow-camera-right={9}
        shadow-camera-top={9}
        shadow-camera-bottom={-9}
        shadow-camera-near={1}
        shadow-camera-far={32}
        shadow-bias={-0.0004}
      />
      <pointLight position={[-7, 2, 5]} intensity={0.5} color={palette.ray} />
      <pointLight position={[7, -1, -4]} intensity={0.35} color={palette.water} />
    </>
  );
}