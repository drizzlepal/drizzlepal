"use client";

// 标签云跑马灯兜底（唯一参与水合的客户端代码，约 40 行）。
//
// 部分浏览器（省电模式、禁用动画、低电量）会连 CSS animation 一起停掉，
// 表现为「能滚动的行其实纹丝不动」。这里在挂载 1.2s 后检查每个轨道的 transform
// 是否真的变了，没变就用 requestAnimationFrame 自己推位移，速度沿用 CSS 上配置的
// animation-duration。标签本身由服务端渲染成 <Link>，不参与水合。

import * as React from "react";

export function TagCloudMarqueeFallback({ children }: { children: React.ReactNode }) {
  const rootRef = React.useRef<HTMLDivElement>(null);

  React.useEffect(() => {
    const root = rootRef.current;
    if (!root) return;
    const tracks = Array.from(root.querySelectorAll<HTMLElement>(".dp-tag-marquee"));
    if (tracks.length === 0) return;

    const timers: number[] = [];
    const frames: number[] = [];

    const probe = window.setTimeout(() => {
      tracks.forEach((track) => {
        const before = getComputedStyle(track).transform;
        timers.push(
          window.setTimeout(() => {
            if (getComputedStyle(track).transform !== before) {
              return; // CSS 动画正常工作
            }
            const half = track.scrollWidth / 2;
            if (half <= 0) return;
            const durationSeconds = Number.parseFloat(getComputedStyle(track).animationDuration) || 60;
            const pxPerMs = half / (durationSeconds * 1000);
            let offset = 0;
            let last = performance.now();
            const step = (now: number) => {
              offset = (offset + (now - last) * pxPerMs) % half;
              last = now;
              track.style.transform = `translate3d(${-offset}px, 0, 0)`;
              frames.push(requestAnimationFrame(step));
            };
            frames.push(requestAnimationFrame(step));
          }, 600),
        );
      });
    }, 1200);

    return () => {
      window.clearTimeout(probe);
      timers.forEach((id) => window.clearTimeout(id));
      frames.forEach((id) => cancelAnimationFrame(id));
    };
  }, []);

  return <div ref={rootRef}>{children}</div>;
}
