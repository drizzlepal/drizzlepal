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
  const padding = 10;
  const plotW = w - padding * 2;
  const plotH = h - padding * 2;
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
  const peakY = h - padding - plotH;

  return (
    <div className="flex w-full flex-col gap-1">
      <div className="relative h-[5.5rem] w-full">
        <svg viewBox={`0 0 ${w} ${h}`} className="size-full" preserveAspectRatio="none">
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
            vectorEffect="non-scaling-stroke"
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
      </div>
      <div className="flex justify-between text-[0.625rem] text-tel-faint">
        <span>峰值 {max} 条/小时</span>
        <span>当前 {counts[anchorHour]} 条</span>
      </div>
    </div>
  );
}
