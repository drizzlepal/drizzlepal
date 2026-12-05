"use client";

import dynamic from "next/dynamic";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";

import { ControlPanel } from "@/components/control-panel";
import type { AquariumConfig, TimeOfDay } from "@/lib/types";
import { UnderwaterAudio } from "@/lib/underwater-audio";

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
  const [soundOn, setSoundOn] = useState(true);
  const audioRef = useRef<UnderwaterAudio | null>(null);

  // 音效生命周期：受自动播放策略限制，首次用户手势后启动。
  useEffect(() => {
    if (!soundOn) {
      audioRef.current?.stop();
      audioRef.current = null;
      return;
    }
    const audio = new UnderwaterAudio();
    audioRef.current = audio;
    const start = () => {
      void audio.start().catch(() => {});
    };
    window.addEventListener("pointerdown", start, { once: true });
    window.addEventListener("keydown", start, { once: true });
    return () => {
      window.removeEventListener("pointerdown", start);
      window.removeEventListener("keydown", start);
      audio.stop();
      if (audioRef.current === audio) audioRef.current = null;
    };
  }, [soundOn]);

  const toggleSound = useCallback(() => setSoundOn((v) => !v), []);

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
        soundOn={soundOn}
        onToggleSound={toggleSound}
      />
    </main>
  );
}