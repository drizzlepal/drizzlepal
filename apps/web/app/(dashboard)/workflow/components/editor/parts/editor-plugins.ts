"use client";

/**
 * Flowgram 编辑器插件配置：网格吸附、自动布局、小地图。
 */
import { createFreeSnapPlugin } from "@flowgram.ai/free-snap-plugin";
import { createFreeAutoLayoutPlugin } from "@flowgram.ai/free-auto-layout-plugin";
import { createMinimapPlugin } from "@flowgram.ai/minimap-plugin";
import type { FreeLayoutPluginContext, Plugin } from "@flowgram.ai/free-layout-editor";

export function createEditorPlugins(): (
  ctx: FreeLayoutPluginContext,
) => Plugin[] {
  return () => [
    createFreeSnapPlugin({ gridSize: 20, enableGridSnapping: true }),
    createFreeAutoLayoutPlugin({
      layoutConfig: {
        rankdir: "TB", // 从上到下布局
        nodesep: 80, // 节点间距
        ranksep: 100, // 层级间距
      },
    }),
    createMinimapPlugin({
      // canvas 2D 无法使用 CSS 变量，用半透明中性色同时适配明暗主题。
      // containerStyles 覆盖外层容器的默认 fixed right:30/bottom:70，抬高避开底部按钮行
      canvasStyle: {
        canvasBackground: "rgba(0,0,0,0.2)",
        canvasBorderRadius: 8,
        viewportBackground: "rgba(128,128,128,0.25)",
        viewportBorderColor: "rgba(128,128,128,0.9)",
        nodeColor: "rgba(99,102,241,0.85)",
        overlayColor: "rgba(0,0,0,0.35)",
      },
      containerStyles: { bottom: "6.5rem" },
      // panel 是 DOM，可用 CSS 变量跟随明暗主题（canvas 内部则只能用具体色值）
      panelStyles: {
        backgroundColor: "var(--card, #18181b)",
        border: "1px solid var(--border, rgba(128,128,128,0.35))",
        boxShadow: "none",
      },
    }),
  ];
}
