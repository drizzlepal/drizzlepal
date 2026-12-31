"use client";

import { appearanceGroupToken, toNumber } from "@/lib/models/appearance";

import { Section, setGroupPath, SliderRow, type ControlContext } from "./shared";

export function DensityControls({ controls }: { controls: ControlContext }) {
  const read = (key: string, fallback: number) =>
    toNumber(appearanceGroupToken(controls.appearance, "density", [key]), fallback);

  return (
    <Section title="密度与间距" hint="控件高度 / 页面留白">
      <SliderRow
        label="控件高度"
        value={read("control", 2.125)}
        min={1.5}
        max={3.5}
        step={0.125}
        onChange={(value) => setGroupPath(controls.update, "density", ["control"], value)}
      />
      <SliderRow
        label="页面间距"
        value={read("page", 1.75)}
        min={0.75}
        max={3}
        step={0.125}
        onChange={(value) => setGroupPath(controls.update, "density", ["page"], value)}
      />
      <SliderRow
        label="区块间距"
        value={read("section", 1.25)}
        min={0.5}
        max={2.5}
        step={0.125}
        onChange={(value) => setGroupPath(controls.update, "density", ["section"], value)}
      />
    </Section>
  );
}