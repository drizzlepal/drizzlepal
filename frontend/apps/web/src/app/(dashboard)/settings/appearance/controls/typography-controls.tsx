"use client";

import {
  appearanceGroupToken,
  isRecord,
  round3,
  toNumber,
  TYPE_LEVELS,
  TYPE_SIZE_DEFAULT,
  type TypeLevel,
} from "@/lib/models/appearance";

import { Section, SliderRow, type ControlContext } from "./shared";

const TYPE_LABELS: Record<TypeLevel, string> = {
  xs: "微型",
  sm: "小号",
  md: "常规",
  lg: "大号",
  xl: "标题",
  display: "展示",
};

export function TypographyControls({ controls }: { controls: ControlContext }) {
  const typeGroup = appearanceGroupToken(controls.appearance, "type", []);
  const sizes =
    isRecord(typeGroup) && isRecord(typeGroup.sizes) ? typeGroup.sizes : {};
  const scale = toNumber(typeGroup && isRecord(typeGroup) ? typeGroup.scale : undefined, 1);

  const readSize = (level: TypeLevel) =>
    toNumber(sizes[level], round3(TYPE_SIZE_DEFAULT[level] * scale));

  const setScale = (nextScale: number) => {
    const nextSizes: Record<string, number> = {};
    for (const level of TYPE_LEVELS) {
      nextSizes[level] = round3(TYPE_SIZE_DEFAULT[level] * nextScale);
    }
    controls.update((current) => {
      const tokens = isRecord(current.tokens) ? { ...current.tokens } : {};
      tokens.type = { ...(isRecord(tokens.type) ? tokens.type : {}), scale: nextScale, sizes: nextSizes };
      return { ...current, tokens };
    });
  };

  const setSize = (level: TypeLevel, value: number) => {
    controls.update((current) => {
      const tokens = isRecord(current.tokens) ? { ...current.tokens } : {};
      const group = isRecord(tokens.type) ? tokens.type : {};
      tokens.type = { ...group, sizes: { ...(isRecord(group.sizes) ? group.sizes : {}), [level]: value } };
      return { ...current, tokens };
    });
  };

  return (
    <Section title="排版字号" hint="缩放 + 分档微调">
      <SliderRow
        label="全局字号缩放"
        value={scale}
        min={0.75}
        max={1.25}
        step={0.05}
        suffix="×"
        onChange={setScale}
      />
      {TYPE_LEVELS.map((level) => (
        <SliderRow
          key={level}
          label={TYPE_LABELS[level]}
          value={readSize(level)}
          min={0.5}
          max={3}
          step={0.0625}
          onChange={(value) => setSize(level, value)}
        />
      ))}
    </Section>
  );
}