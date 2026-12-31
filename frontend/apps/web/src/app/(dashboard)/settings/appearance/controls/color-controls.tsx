"use client";

import { modeColorValue, modeSetToken, modeTokenSet } from "@/lib/models/appearance";

import {
  ColorRow,
  ColorRowGroup,
  Section,
  setGroupPath,
  type ColorRowDef,
  type ControlContext,
} from "./shared";

const BRAND_ROWS: ColorRowDef[] = [
  {
    label: "主色",
    group: "base",
    path: ["primary"],
    varName: "--primary",
    light: "rgba(59, 130, 246, 1)",
    dark: "rgba(96, 165, 250, 1)",
  },
  {
    label: "聚焦环",
    group: "base",
    path: ["ring"],
    varName: "--ring",
    light: "rgba(0, 113, 227, 0.35)",
    dark: "rgba(64, 156, 255, 0.42)",
  },
];

const EMPHASIS_ROWS: ColorRowDef[] = [
  {
    label: "强调背景",
    group: "brand",
    path: ["bg"],
    varName: "--bg",
    light: "#f5f5f7",
    dark: "#0b0b0f",
  },
  {
    label: "薄荷色",
    group: "brand",
    path: ["mint"],
    varName: "--mint",
    light: "#eef7ff",
    dark: "#102134",
  },
  {
    label: "薰衣草色",
    group: "brand",
    path: ["lavender"],
    varName: "--lavender",
    light: "#eef1ff",
    dark: "#171929",
  },
  {
    label: "珊瑚色",
    group: "brand",
    path: ["coral"],
    varName: "--coral",
    light: "#fff1ee",
    dark: "#29171a",
  },
];

const STATUS_ROWS: ColorRowDef[] = [
  {
    label: "成功",
    group: "status",
    path: ["success"],
    varName: "--dp-status-success",
    light: "rgba(22, 163, 74, 1)",
    dark: "rgba(74, 222, 128, 1)",
  },
  {
    label: "运行中",
    group: "status",
    path: ["running"],
    varName: "--dp-status-running",
    light: "rgba(37, 99, 235, 1)",
    dark: "rgba(96, 165, 250, 1)",
  },
  {
    label: "警告",
    group: "status",
    path: ["warning"],
    varName: "--dp-status-warning",
    light: "rgba(217, 119, 6, 1)",
    dark: "rgba(251, 191, 36, 1)",
  },
  {
    label: "危险",
    group: "status",
    path: ["danger"],
    varName: "--dp-status-danger",
    light: "rgba(220, 38, 38, 1)",
    dark: "rgba(248, 113, 113, 1)",
  },
  {
    label: "破坏性操作",
    group: "base",
    path: ["destructive"],
    varName: "--destructive",
    light: "rgba(220, 38, 38, 1)",
    dark: "rgba(248, 113, 113, 1)",
  },
];

const TEXT_ROWS: ColorRowDef[] = [
  {
    label: "正文前景",
    group: "base",
    path: ["foreground"],
    varName: "--foreground",
    light: "rgba(29, 29, 31, 1)",
    dark: "rgba(245, 245, 247, 1)",
  },
  {
    label: "次要文字",
    group: "base",
    path: ["mutedForeground"],
    varName: "--muted-foreground",
    light: "rgba(110, 110, 115, 1)",
    dark: "rgba(152, 152, 157, 1)",
  },
  {
    label: "次级前景",
    group: "base",
    path: ["secondaryForeground"],
    varName: "--secondary-foreground",
    light: "rgba(49, 49, 51, 1)",
    dark: "rgba(245, 245, 247, 1)",
  },
  {
    label: "强调前景",
    group: "base",
    path: ["accentForeground"],
    varName: "--accent-foreground",
    light: "rgba(50, 50, 52, 1)",
    dark: "rgba(247, 248, 250, 1)",
  },
];

export function BrandControls({ controls }: { controls: ControlContext }) {
  return (
    <Section title="品牌色">
      <ColorRowGroup
        controls={controls}
        defs={BRAND_ROWS}
        onPatch={(def, color, ctx) => {
          if (def.path[0] !== "primary") return [];
          const prevRing = modeSetToken(
            modeTokenSet(controls.appearance, ctx.modeSet),
            def.group,
            ["ring"],
          );
          return [
            {
              path: ["ring"],
              value: modeColorValue(ctx.modeSet, prevRing, color, ctx.theme),
            },
          ];
        }}
      />
    </Section>
  );
}

export function EmphasisControls({ controls }: { controls: ControlContext }) {
  const modeSet = modeTokenSet(controls.appearance, controls.pref);
  const textToken = modeSetToken(modeSet, "brand", ["text"]);
  const textMutedToken = modeSetToken(modeSet, "brand", ["textMuted"]);
  return (
    <Section title="强调面板" hint="历史配色兼容">
      <ColorRowGroup controls={controls} defs={EMPHASIS_ROWS} />
      <ColorRow
        theme={controls.themeMode}
        label="强调文字"
        token={textToken}
        varName="--text"
        fallback={controls.themeMode === "dark" ? "rgba(245, 245, 247, 1)" : "rgba(29, 29, 31, 1)"}
        onChange={(color) =>
          setGroupPath(
            controls.update,
            "modes",
            [controls.pref, "brand", "text"],
            modeColorValue(controls.pref, textToken, color, controls.themeMode),
          )
        }
      />
      <ColorRow
        theme={controls.themeMode}
        label="强调次要文字"
        token={textMutedToken}
        varName="--text-muted"
        fallback={controls.themeMode === "dark" ? "rgba(152, 152, 157, 1)" : "rgba(110, 110, 115, 1)"}
        onChange={(color) =>
          setGroupPath(
            controls.update,
            "modes",
            [controls.pref, "brand", "textMuted"],
            modeColorValue(controls.pref, textMutedToken, color, controls.themeMode),
          )
        }
      />
    </Section>
  );
}

export function StatusControls({ controls }: { controls: ControlContext }) {
  return (
    <Section title="状态色" hint="成功 / 进行 / 警示 / 危险">
      <ColorRowGroup controls={controls} defs={STATUS_ROWS} />
    </Section>
  );
}

export function TextControls({ controls }: { controls: ControlContext }) {
  return (
    <Section title="文本色">
      <ColorRowGroup controls={controls} defs={TEXT_ROWS} />
    </Section>
  );
}