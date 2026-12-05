"use client";

import dynamic from "next/dynamic";
import { useCallback, useMemo, useState } from "react";

import { ControlPanel } from "@/components/control-panel";
import type { AquariumConfig, TimeOfDay } from "@/lib/types";

const AquariumCanvas = dynamic(
  () => import("@/components/aquarium/aquarium-canvas"),
  {
    ssr: false,
    loading: () => (
      <div className="flex h-full w-full items-center justify-center bg-[#0a1430]">
        <div className="flex flex-col items-center gap-3 text-white/70">
          <div className="size-10 animate-spin rounded-full border-2 border-white/20 border-t-white/80" />
          <p className="text-sm tracking-wide">正在注入水体…</p>
        </div>
      </div>
    ),
  },
);

const INITIAL_CONFIG: AquariumConfig = {
  fishCount: 8,
  showPlants: true,
  showBubbles: true,
  showRays: true,
  current: 0.8,
  timeOfDay: "day",
  paused: false,
  feedSignal: 0,
};

export function AquariumApp() {
  const [config, setConfig] = useState<AquariumConfig>(INITIAL_CONFIG);

  const patch = useCallback((next: Partial<AquariumConfig>) => {
    setConfig((prev) => ({ ...prev, ...next }));
  }, []);

  const feed = useCallback(() => {
    setConfig((prev) => ({ ...prev, feedSignal: prev.feedSignal + 1 }));
  }, []);

  const reset = useCallback(() => setConfig(INITIAL_CONFIG), []);

  const setTimeOfDay = useCallback(
    (timeOfDay: TimeOfDay) => patch({ timeOfDay }),
    [patch],
  );

  const canvas = useMemo(
    () => <AquariumCanvas config={config} />,
    [config],
  );

  return (
    <main className="relative h-screen w-screen overflow-hidden bg-[#0a1430]">
      <div className="absolute inset-0">{canvas}</div>
      <ControlPanel
        config={config}
        onChange={patch}
        onFeed={feed}
        onReset={reset}
        onTimeOfDay={setTimeOfDay}
      />
    </main>
  );
}