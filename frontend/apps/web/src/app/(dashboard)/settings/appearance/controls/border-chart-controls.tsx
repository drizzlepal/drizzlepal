"use client";

import { ColorRowGroup, Section, type ColorRowDef, type ControlContext } from "./shared";

const BORDER_ROWS: ColorRowDef[] = [
  {
    label: "默认边框",
    group: "base",
    path: ["border"],
    varName: "--border",
    light: "rgba(15, 23, 42, 0.08)",
    dark: "rgba(255, 255, 255, 0.1)",
  },
  {
    label: "输入控件",
    group: "base",
    path: ["input"],
    varName: "--input",
    light: "rgba(255, 255, 255, 0.74)",
    dark: "rgba(255, 255, 255, 0.06)",
  },
  {
    label: "细边框",
    group: "border",
    path: ["subtle"],
    varName: "--dp-border-subtle",
    light: "rgba(15, 23, 42, 0.08)",
    dark: "rgba(255, 255, 255, 0.1)",
  },
  {
    label: "强边框",
    group: "border",
    path: ["strong"],
    varName: "--dp-border-strong",
    light: "rgba(15, 23, 42, 0.14)",
    dark: "rgba(255, 255, 255, 0.16)",
  },
];

export function BorderControls({ controls }: { controls: ControlContext }) {
  return (
    <Section title="边框与输入">
      <ColorRowGroup controls={controls} defs={BORDER_ROWS} />
    </Section>
  );
}

const CHART_ROWS: ColorRowDef[] = [
  {
    label: "图表 1",
    group: "base",
    path: ["chart", "1"],
    varName: "--chart-1",
    light: "rgba(59, 130, 246, 1)",
    dark: "rgba(96, 165, 250, 1)",
  },
  {
    label: "图表 2",
    group: "base",
    path: ["chart", "2"],
    varName: "--chart-2",
    light: "rgba(16, 185, 129, 1)",
    dark: "rgba(52, 211, 153, 1)",
  },
  {
    label: "图表 3",
    group: "base",
    path: ["chart", "3"],
    varName: "--chart-3",
    light: "rgba(99, 102, 241, 1)",
    dark: "rgba(129, 140, 248, 1)",
  },
  {
    label: "图表 4",
    group: "base",
    path: ["chart", "4"],
    varName: "--chart-4",
    light: "rgba(245, 158, 11, 1)",
    dark: "rgba(251, 191, 36, 1)",
  },
  {
    label: "图表 5",
    group: "base",
    path: ["chart", "5"],
    varName: "--chart-5",
    light: "rgba(236, 72, 153, 1)",
    dark: "rgba(244, 114, 182, 1)",
  },
];

export function ChartControls({ controls }: { controls: ControlContext }) {
  return (
    <Section title="图表配色" hint="1–5 序列">
      <ColorRowGroup controls={controls} defs={CHART_ROWS} />
    </Section>
  );
}