"use client";

import {
  modeColorValue,
  modeSetToken,
  modeTokenSet,
  readThemeToken,
} from "@/lib/models/appearance";

import {
  ColorRow,
  ColorRowGroup,
  parseAlpha,
  Section,
  setAlpha,
  setGroupPath,
  SliderRow,
  type ColorRowDef,
  type ControlContext,
} from "./shared";

const BASE_SURFACE_ROWS: ColorRowDef[] = [
  {
    label: "页面背景",
    group: "base",
    path: ["background"],
    varName: "--background",
    light: "#f5f5f7",
    dark: "#0b0b0f",
  },
  {
    label: "卡片面板",
    group: "base",
    path: ["card"],
    varName: "--card",
    light: "rgba(255, 255, 255, 0.74)",
    dark: "rgba(28, 28, 30, 0.72)",
  },
  {
    label: "弹层浮层",
    group: "base",
    path: ["popover"],
    varName: "--popover",
    light: "rgba(255, 255, 255, 0.82)",
    dark: "rgba(28, 28, 30, 0.82)",
  },
  {
    label: "次级面板",
    group: "base",
    path: ["secondary"],
    varName: "--secondary",
    light: "rgba(255, 255, 255, 0.56)",
    dark: "rgba(255, 255, 255, 0.08)",
  },
  {
    label: "弱化背景",
    group: "base",
    path: ["muted"],
    varName: "--muted",
    light: "rgba(255, 255, 255, 0.48)",
    dark: "rgba(255, 255, 255, 0.06)",
  },
  {
    label: "强调背景",
    group: "base",
    path: ["accent"],
    varName: "--accent",
    light: "rgba(255, 255, 255, 0.88)",
    dark: "rgba(255, 255, 255, 0.1)",
  },
  {
    label: "侧边栏背景",
    group: "base",
    path: ["sidebar", "background"],
    varName: "--sidebar",
    light: "rgba(255, 255, 255, 0.72)",
    dark: "rgba(28, 28, 30, 0.74)",
  },
  {
    label: "侧边栏文字",
    group: "base",
    path: ["sidebar", "foreground"],
    varName: "--sidebar-foreground",
    light: "rgba(29, 29, 31, 1)",
    dark: "rgba(245, 245, 247, 1)",
  },
  {
    label: "侧边栏边框",
    group: "base",
    path: ["sidebar", "border"],
    varName: "--sidebar-border",
    light: "rgba(15, 23, 42, 0.08)",
    dark: "rgba(255, 255, 255, 0.1)",
  },
];

const SURFACE_LAYER_ROWS: ColorRowDef[] = [
  {
    label: "表面 1",
    group: "surface",
    path: ["surface1"],
    varName: "--dp-surface-1",
    light: "rgba(255, 255, 255, 0.74)",
    dark: "rgba(255, 255, 255, 0.06)",
  },
  {
    label: "表面 2",
    group: "surface",
    path: ["surface2"],
    varName: "--dp-surface-2",
    light: "rgba(255, 255, 255, 0.56)",
    dark: "rgba(255, 255, 255, 0.04)",
  },
  {
    label: "内嵌表面",
    group: "surface",
    path: ["inset"],
    varName: "--dp-surface-inset",
    light: "rgba(15, 23, 42, 0.035)",
    dark: "rgba(255, 255, 255, 0.035)",
  },
  {
    label: "表格表头",
    group: "surface",
    path: ["tableHeader"],
    varName: "--dp-table-header",
    light: "rgba(255, 255, 255, 0.72)",
    dark: "rgba(23, 23, 27, 0.94)",
  },
  {
    label: "表格悬停",
    group: "surface",
    path: ["tableRowHover"],
    varName: "--dp-table-row-hover",
    light: "rgba(15, 23, 42, 0.06)",
    dark: "rgba(255, 255, 255, 0.06)",
  },
];

export function PanelSurfaceControls({ controls }: { controls: ControlContext }) {
  return (
    <Section title="面板与表面">
      <ColorRowGroup controls={controls} defs={BASE_SURFACE_ROWS} />
      <ColorRowGroup controls={controls} defs={SURFACE_LAYER_ROWS} />
    </Section>
  );
}

export function OverlayControls({ controls }: { controls: ControlContext }) {
  const modeSet = modeTokenSet(controls.appearance, controls.pref);
  const overlayToken = modeSetToken(modeSet, "surface", ["overlay"]);
  const overlayFallback =
    controls.themeMode === "dark" ? "rgba(10, 10, 14, 0.68)" : "rgba(10, 10, 14, 0.5)";
  const overlayValue = readThemeToken(overlayToken, controls.themeMode) || overlayFallback;
  const overlayAlpha = parseAlpha(overlayValue);

  const writeOverlay = (next: string) =>
    setGroupPath(
      controls.update,
      "modes",
      [controls.pref, "surface", "overlay"],
      modeColorValue(controls.pref, overlayToken, next, controls.themeMode),
    );

  return (
    <Section title="遮罩层">
      <SliderRow
        label="遮罩浓度"
        value={overlayAlpha}
        min={0}
        max={1}
        step={0.01}
        suffix="%"
        formatter={(value) => String(Math.round(value * 100))}
        onChange={(value) => {
          const next = setAlpha(overlayValue, roundAlpha(value));
          writeOverlay(next);
        }}
      />
      <ColorRow
        theme={controls.themeMode}
        label="遮罩颜色"
        token={overlayToken}
        varName="--dp-overlay"
        fallback={overlayFallback}
        onChange={(color) => writeOverlay(color)}
      />
    </Section>
  );
}

function roundAlpha(value: number): number {
  return Math.round(value * 100) / 100;
}