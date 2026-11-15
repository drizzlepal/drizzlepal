"use client";

interface HourlyWaveformProps {
  counts: number[];
  anchorHour: number;
  max: number;
}

/** 24h 流量波形：小时桶面积图，标注峰值与当前小时。 */
export function HourlyWaveform({
  counts,
  anchorHour,
  max,
}: HourlyWaveformProps) {
  const w = 260;
  const h = 100;
  const padding = 14;
  const plotW = w - padding * 2;
  const plotH = h - padding * 2 - 10;
  const step = plotW / 23;

  const points = counts
    .map((c, i) => {
      const x = padding + i * step;
      const y = h - padding - (c / max) * plotH;
      return `${x},${y}`;
    })
    .join(" ");

  const areaPoints = `L ${padding},${h - padding} L ${padding + 23 * step},${h - padding}`;

  const peakIdx = counts.indexOf(max);
  const peakX = padding + peakIdx * step;
  const peakY = h - padding - (max / max) * plotH;

  return (
    <div className="relative w-full h-[10rem]">
      <svg viewBox={`0 0 ${w} ${h}`} className="size-full">
        <polyline
          points={
            padding + "," + (h - padding) + " " + points + " " + areaPoints
          }
          fill="var(--tel-cyan)"
          fillOpacity="0.12"
          stroke="none"
        />
        <polyline
          points={points}
          fill="none"
          stroke="var(--tel-cyan)"
          strokeWidth="1.5"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        {(counts[anchorHour] ?? 0) > 0 && (
          <circle
            cx={padding + anchorHour * step}
            cy={h - padding - ((counts[anchorHour] ?? 0) / max) * plotH}
            r="3"
            fill="var(--tel-cyan)"
            className="tel-glow-cyan"
          />
        )}
        <circle
          cx={peakX}
          cy={peakY}
          r="3"
          fill="var(--tel-violet)"
          className="tel-glow-violet"
        />
      </svg>
      <div className="mt-2 flex justify-between text-[0.625rem] text-tel-faint">
        <span>0 h</span>
        <span>24 h</span>
      </div>
      <p className="absolute bottom-1 left-1 tel-mono text-xs text-tel-text">
        峰值 {max} 条/小时 · 当前 {counts[anchorHour]} 条
      </p>
    </div>
  );
}
