"use client";

import {
  ChevronUp,
  CircleDot,
  Fish,
  Maximize,
  Minimize,
  Moon,
  Pause,
  Play,
  RotateCcw,
  Sparkles,
  Sprout,
  Sun,
  Sunset,
  Utensils,
  Volume2,
  VolumeX,
  Waves,
} from "lucide-react";
import type { LucideIcon } from "lucide-react";
import { useCallback, useEffect, useState } from "react";

import { SPECIES } from "@/lib/fish-species";
import type { AquariumConfig, TimeOfDay } from "@/lib/types";

interface ControlPanelProps {
  config: AquariumConfig;
  onChange: (next: Partial<AquariumConfig>) => void;
  onFeed: () => void;
  onReset: () => void;
  onTimeOfDay: (time: TimeOfDay) => void;
  soundOn: boolean;
  onToggleSound: () => void;
}

const TIME_OPTIONS: { value: TimeOfDay; label: string; Icon: LucideIcon }[] = [
  { value: "day", label: "白昼", Icon: Sun },
  { value: "dusk", label: "黄昏", Icon: Sunset },
  { value: "night", label: "夜晚", Icon: Moon },
];

export function ControlPanel({
  config,
  onChange,
  onFeed,
  onReset,
  onTimeOfDay,
  soundOn,
  onToggleSound,
}: ControlPanelProps) {
  const [collapsed, setCollapsed] = useState(false);
  const [isFullscreen, setIsFullscreen] = useState(false);

  // 监听全屏状态变化（含用户按 Esc 退出）。
  useEffect(() => {
    const onChange = () => setIsFullscreen(Boolean(document.fullscreenElement));
    document.addEventListener("fullscreenchange", onChange);
    return () => document.removeEventListener("fullscreenchange", onChange);
  }, []);

  // Esc 退出全屏（浏览器默认行为之外的兜底）。
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape" && document.fullscreenElement) {
        void document.exitFullscreen().catch(() => {});
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  const toggleFullscreen = useCallback(() => {
    if (document.fullscreenElement) {
      void document.exitFullscreen().catch(() => {});
    } else {
      void document.documentElement.requestFullscreen().catch(() => {});
    }
  }, []);

  const fullscreenButton = (
    <button
      type="button"
      onClick={toggleFullscreen}
      title={isFullscreen ? "退出全屏 (Esc)" : "全屏"}
      className="ui-button ui-button-ghost ui-button-size-icon-sm"
    >
      {isFullscreen ? <Minimize className="size-4" /> : <Maximize className="size-4" />}
    </button>
  );

  const soundButton = (
    <button
      type="button"
      onClick={onToggleSound}
      title={soundOn ? "关闭音效" : "开启音效"}
      className="ui-button ui-button-ghost ui-button-size-icon-sm"
    >
      {soundOn ? <Volume2 className="size-4" /> : <VolumeX className="size-4" />}
    </button>
  );

  // 收起态：只保留悬浮按钮。
  if (collapsed) {
    return (
      <div className="absolute left-4 top-4 z-10 flex gap-2 sm:left-6 sm:top-6">
        <button
          type="button"
          onClick={() => setCollapsed(false)}
          title="展开控制面板"
          className="ui-surface ui-button ui-button-size-icon pointer-events-auto text-foreground shadow-lg backdrop-blur-xl"
        >
          <Fish className="size-5" />
        </button>
        {soundButton}
        {fullscreenButton}
      </div>
    );
  }

  return (
    <div className="pointer-events-none absolute inset-x-0 top-0 z-10 flex justify-between gap-4 p-4 sm:p-6">
      <div className="ui-surface pointer-events-auto w-full max-w-xs p-4 text-foreground shadow-lg backdrop-blur-xl">
        <header className="flex items-center gap-2">
          <span className="grid size-9 place-items-center rounded-dp-control bg-primary/12 text-primary">
            <Fish className="size-5" />
          </span>
          <div className="min-w-0">
            <h1 className="ui-card-title truncate text-base">仿生生态浴缸</h1>
            <p className="text-dp-xs text-muted-foreground">Bionic 3D Aquarium</p>
          </div>
          <div className="ml-auto flex items-center gap-0.5">
            {soundButton}
            {fullscreenButton}
            <button
              type="button"
              onClick={onReset}
              title="重置"
              className="ui-button ui-button-ghost ui-button-size-icon-sm"
            >
              <RotateCcw className="size-4" />
            </button>
            <button
              type="button"
              onClick={() => setCollapsed(true)}
              title="收起"
              className="ui-button ui-button-ghost ui-button-size-icon-sm"
            >
              <ChevronUp className="size-4" />
            </button>
          </div>
        </header>

        <div className="mt-4 space-y-4">
          <SliderRow
            label="鱼群数量"
            Icon={Fish}
            value={config.fishCount}
            min={1}
            max={24}
            step={1}
            suffix="尾"
            onChange={(fishCount) => onChange({ fishCount })}
          />
          <SliderRow
            label="水流强度"
            Icon={Waves}
            value={config.current}
            min={0}
            max={2}
            step={0.05}
            format={(v) => v.toFixed(2)}
            onChange={(current) => onChange({ current })}
          />

          <div>
            <p className="mb-2 text-dp-xs font-semibold text-muted-foreground">光照时段</p>
            <div className="grid grid-cols-3 gap-1.5">
              {TIME_OPTIONS.map(({ value, label, Icon }) => {
                const active = config.timeOfDay === value;
                return (
                  <button
                    key={value}
                    type="button"
                    onClick={() => onTimeOfDay(value)}
                    className={`ui-button flex flex-col items-center gap-1 py-2 text-dp-xs ${
                      active ? "ui-button-default" : "ui-button-outline text-muted-foreground"
                    }`}
                  >
                    <Icon className="size-4" />
                    {label}
                  </button>
                );
              })}
            </div>
          </div>

          <div>
            <p className="mb-2 text-dp-xs font-semibold text-muted-foreground">生态元素</p>
            <div className="grid grid-cols-3 gap-1.5">
              <ToggleChip
                label="水草"
                Icon={Sprout}
                active={config.showPlants}
                onClick={() => onChange({ showPlants: !config.showPlants })}
              />
              <ToggleChip
                label="气泡"
                Icon={CircleDot}
                active={config.showBubbles}
                onClick={() => onChange({ showBubbles: !config.showBubbles })}
              />
              <ToggleChip
                label="光束"
                Icon={Sparkles}
                active={config.showRays}
                onClick={() => onChange({ showRays: !config.showRays })}
              />
            </div>
          </div>

          <div>
            <p className="mb-2 text-dp-xs font-semibold text-muted-foreground">混养鱼种</p>
            <div className="flex flex-wrap gap-1.5">
              {SPECIES.map((s) => (
                <span
                  key={s.id}
                  className="ui-badge ui-badge-secondary flex items-center gap-1.5 py-1"
                >
                  <span className="size-2 rounded-full" style={{ backgroundColor: s.texture.base }} />
                  {s.name}
                </span>
              ))}
            </div>
          </div>

          <div className="flex gap-2 pt-1">
            <button type="button" onClick={onFeed} className="ui-button ui-button-default ui-button-size-default flex-1">
              <Utensils className="size-4" />
              投喂
            </button>
            <button
              type="button"
              onClick={() => onChange({ paused: !config.paused })}
              className="ui-button ui-button-outline ui-button-size-default flex-1"
            >
              {config.paused ? (
                <>
                  <Play className="size-4" />
                  继续
                </>
              ) : (
                <>
                  <Pause className="size-4" />
                  暂停
                </>
              )}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}

interface SliderRowProps {
  label: string;
  Icon: LucideIcon;
  value: number;
  min: number;
  max: number;
  step: number;
  onChange: (value: number) => void;
  suffix?: string;
  format?: (value: number) => string;
}

function SliderRow({ label, Icon, value, min, max, step, onChange, suffix, format }: SliderRowProps) {
  const display = format ? format(value) : String(value);
  return (
    <div>
      <div className="mb-1.5 flex items-center justify-between">
        <span className="flex items-center gap-1.5 text-dp-xs font-semibold text-muted-foreground">
          <Icon className="size-3.5" />
          {label}
        </span>
        <span className="font-mono text-dp-xs text-foreground">
          {display}
          {suffix}
        </span>
      </div>
      <input
        type="range"
        min={min}
        max={max}
        step={step}
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        className="h-1.5 w-full cursor-pointer appearance-none rounded-full bg-primary/15 accent-primary"
      />
    </div>
  );
}

interface ToggleChipProps {
  label: string;
  Icon: LucideIcon;
  active: boolean;
  onClick: () => void;
}

function ToggleChip({ label, Icon, active, onClick }: ToggleChipProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`ui-button flex flex-col items-center gap-1 py-2 text-dp-xs ${
        active ? "ui-button-default" : "ui-button-outline text-muted-foreground"
      }`}
    >
      <Icon className="size-4" />
      {label}
    </button>
  );
}