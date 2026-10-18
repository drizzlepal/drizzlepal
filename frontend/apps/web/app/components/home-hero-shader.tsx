"use client";

import * as React from "react";
import { Shader, Aurora, FloatingParticles } from "shaders/react";
import styles from "./home-hero-blobs.module.css";

import { useTheme } from "@workspace/ui/components/theme-provider";

/**
 * 首页 hero 的 WebGPU 动效层（shaders.com 免费组件库）：
 * - Aurora 极光帘 + FloatingParticles 微粒漂移，慢速低强度，锦上添花不抢内容；
 * - 下面常驻一层纯 CSS 渐变光斑（见 home-hero-blobs.module.css），任何浏览器都有环境动效；
 * - WebGPU 不可用 / prefers-reduced-motion / 未挂载时只渲染 CSS 层（零控制台错误）；
 * - 颜色随主题自适应（light 用粉彩、dark 用 Vivid），容器 50% 透明度 + 底部渐隐，
 *   融入 background 而不挡内容。
 */
export function HomeHeroShader({ className }: { className?: string }) {
  const [enabled, setEnabled] = React.useState(false);
  const { resolvedTheme } = useTheme();

  React.useEffect(() => {
    const supported =
      typeof navigator !== "undefined" && "gpu" in (navigator as Navigator & { gpu?: unknown });
    const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    setEnabled(Boolean(supported) && !reduce);
  }, []);

  const dark = resolvedTheme === "dark";

  return (
    <div
      aria-hidden
      className={`pointer-events-none absolute inset-0 overflow-hidden [mask-image:linear-gradient(to_bottom,black_55%,transparent)] ${className ?? ""}`}
    >
      {/* 常驻底层：CSS 光斑漂移（不依赖 WebGPU） */}
      <div className={`${styles.heroBlobs} ${dark ? "" : styles.light}`}>
        <span className={`${styles.blob} ${styles.blobViolet}`} />
        <span className={`${styles.blob} ${styles.blobCyan}`} />
        <span className={`${styles.blob} ${styles.blobBlue}`} />
      </div>

      {enabled && (
        <div className="absolute inset-0 opacity-50">
          <Shader className="h-full w-full">
            <Aurora
              colorA={dark ? "#7c3aed" : "#c4b5fd"}
              colorB={dark ? "#22d3ee" : "#a5f3fc"}
              colorC={dark ? "#3b82f6" : "#bfdbfe"}
              curtainCount={3}
              intensity={dark ? 42 : 20}
              speed={dark ? 2.2 : 1.6}
              waviness={60}
              height={80}
              seed={7}
            />
            <FloatingParticles
              particleColor={dark ? "#bfdbfe" : "#818cf8"}
              count={360}
              particleSize={1.1}
              softness={0.7}
              speed={0.16}
              angle={90}
              speedVariance={0.4}
              randomness={0.35}
              twinkle={0.7}
            />
          </Shader>
        </div>
      )}
    </div>
  );
}
