"use client";

import { appearanceGroupToken, RADIUS_DEFAULT, toNumber } from "@/lib/models/appearance";

import { Section, setGroupPath, SliderRow, type ControlContext } from "./shared";

export function RadiusControls({ controls }: { controls: ControlContext }) {
  const group = (key: string, fallback: number) =>
    toNumber(appearanceGroupToken(controls.appearance, "radius", [key]), fallback);

  const legacyString =
    typeof controls.appearance.radius === "string" ? controls.appearance.radius : "1rem";
  const legacyValue = parseFloat(legacyString) || RADIUS_DEFAULT.dialog;

  return (
    <Section title="圆角" hint="控件 / 表面 / 弹窗">
      <SliderRow
        label="控件圆角"
        value={group("control", RADIUS_DEFAULT.control)}
        min={0}
        max={2}
        step={0.125}
        onChange={(value) => setGroupPath(controls.update, "radius", ["control"], value)}
      />
      <SliderRow
        label="表面圆角"
        value={group("surface", RADIUS_DEFAULT.surface)}
        min={0}
        max={2}
        step={0.125}
        onChange={(value) => setGroupPath(controls.update, "radius", ["surface"], value)}
      />
      <SliderRow
        label="弹窗圆角"
        value={group("dialog", RADIUS_DEFAULT.dialog)}
        min={0}
        max={2}
        step={0.125}
        onChange={(value) => setGroupPath(controls.update, "radius", ["dialog"], value)}
      />
      <SliderRow
        label="整体圆角（旧式）"
        value={legacyValue}
        min={0}
        max={3}
        step={0.125}
        onChange={(value) => controls.update((current) => ({ ...current, radius: `${value}rem` }))}
      />
    </Section>
  );
}