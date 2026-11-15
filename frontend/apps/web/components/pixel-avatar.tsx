"use client";

import * as React from "react";

interface PixelAvatarProps {
  /** 用作随机种子的字符串（如用户名或用户 ID），相同种子生成相同头像。 */
  seed: string;
  /** SVG 渲染分辨率（单位 px），只影响图像清晰度，不影响显示尺寸。显示尺寸由 className/CSS 控制。 */
  size?: number;
  className?: string;
}

/** 将字符串转换为数字种子。 */
function stringToSeed(str: string): number {
  let hash = 0;
  for (let i = 0; i < str.length; i++) {
    hash = ((hash << 5) - hash + str.charCodeAt(i)) | 0;
  }
  return Math.abs(hash);
}

/** 基于种子的简单伪随机数生成器（xorshift）。 */
class SeededRandom {
  private s: number;
  constructor(seed: number) {
    this.s = seed || 1;
  }
  next(): number {
    this.s ^= this.s << 13;
    this.s ^= this.s >>> 17;
    this.s ^= this.s << 5;
    return (this.s >>> 0) / 0xffffffff;
  }
  range(min: number, max: number): number {
    return min + Math.floor(this.next() * (max - min + 1));
  }
}

/** 基于种子生成像素风 SVG 默认头像（服务端渲染安全，无需 document）。 */
function generatePixelAvatarSvg(seed: string, pixelSize = 128): string {
  const rng = new SeededRandom(stringToSeed(seed));
  const grid = 8;
  const cell = pixelSize / grid;

  // 背景色（较深）
  const bgH = rng.range(0, 360);
  const bgColor = `hsl(${bgH}, 70%, 32%)`;

  // 前景色（与背景形成对比）
  const fgH = (bgH + rng.range(130, 230)) % 360;
  const fgColor = `hsl(${fgH}, 80%, 62%)`;
  // 强调色
  const accH = (bgH + rng.range(60, 180)) % 360;
  const accentColor = `hsl(${accH}, 75%, 52%)`;

  // 生成对称像素图案：只生成左半边，镜像到右半边
  const half = Math.floor(grid / 2);
  const rects: string[] = [];
  for (let y = 0; y < grid; y++) {
    for (let x = 0; x < half; x++) {
      if (rng.next() > 0.52) {
        const color = rng.next() > 0.78 ? accentColor : fgColor;
        // 左边
        rects.push(
          `<rect x="${x * cell}" y="${y * cell}" width="${cell}" height="${cell}" fill="${color}" />`,
        );
        // 右边（镜像）
        rects.push(
          `<rect x="${(grid - 1 - x) * cell}" y="${y * cell}" width="${cell}" height="${cell}" fill="${color}" />`,
        );
      }
    }
  }

  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${pixelSize}" height="${pixelSize}" viewBox="0 0 ${pixelSize} ${pixelSize}"><rect width="${pixelSize}" height="${pixelSize}" fill="${bgColor}" />${rects.join("")}</svg>`;
  return `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`;
}

/** 像素风默认头像：基于 seed 确定性生成，相同用户始终显示同一张图。 */
export function PixelAvatar({
  seed,
  size = 128,
  className,
}: PixelAvatarProps) {
  const dataUrl = React.useMemo(() => generatePixelAvatarSvg(seed, size), [
    seed,
    size,
  ]);

  return (
    <img
      src={dataUrl}
      alt="默认头像"
      className={className}
      style={{
        borderRadius: "50%",
        objectFit: "cover",
        background: "transparent",
      }}
      loading="eager"
      decoding="sync"
    />
  );
}
