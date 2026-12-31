"use client";

import {
  appearanceGroup,
  shadowPresetValue,
  toNumber,
  type ShadowPreset,
} from "@/lib/models/appearance";

import { Section, SelectRow, setGroupPath, SliderRow, type ControlContext } from "./shared";

const SHADOW_PRESET_OPTIONS: { value: ShadowPreset; label: string }[] = [
  { value: "subtle", label: "轻量" },
  { value: "soft", label: "柔和" },
  { value: "bold", label: "强烈" },
  { value: "glass", label: "玻璃" },
];

export function ShadowControls({ controls }: { controls: ControlContext }) {
  const shadowGroup = appearanceGroup(controls.appearance, "shadow");
  const preset = shadowPresetValue(shadowGroup?.preset);
  const intensity = toNumber(shadowGroup?.intensity, 1);

  return (
    <Section title="阴影">
      <SelectRow
        label="阴影预设"
        value={preset}
        options={SHADOW_PRESET_OPTIONS}
        onChange={(value) => setGroupPath(controls.update, "shadow", ["preset"], value)}
      />
      <SliderRow
        label="阴影强度"
        value={intensity}
        min={0}
        max={2}
        step={0.05}
        suffix="×"
        onChange={(value) => setGroupPath(controls.update, "shadow", ["intensity"], value)}
      />
    </Section>
  );
}