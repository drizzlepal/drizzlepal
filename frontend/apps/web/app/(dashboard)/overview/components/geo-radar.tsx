"use client";

interface GeoRadarProps {
  data: { province: string; operationCount: number }[];
  total: number;
}

/** 访客地域雷达：省份 Top6 作为轴，操作量为半径，真实数据驱动多边形。 */
export function GeoRadar({ data, total }: GeoRadarProps) {
  const cx = 100;
  const cy = 100;
  const r = 66;
  const max = Math.max(1, ...data.map((d) => d.operationCount));
  const n = Math.max(data.length, 1);

  return (
    <div className="relative size-[13rem] shrink-0">
      <svg viewBox="0 0 200 200" className="size-full">
        {/* 外圈参考圆 */}
        <circle
          cx={cx}
          cy={cy}
          r={r}
          fill="none"
          stroke="var(--tel-border)"
          strokeWidth="1"
        />
        {/* 轴线与刻度标签 */}
        {data.map((d, i) => {
          const angle = (-Math.PI / 2 + (i / n) * 2 * Math.PI) as number;
          const x2 = cx + r * Math.cos(angle);
          const y2 = cy + r * Math.sin(angle);
          const lx = cx + (r + 10) * Math.cos(angle);
          const ly = cy + (r + 10) * Math.sin(angle);
          const ta =
            angle > Math.PI / 2 && angle < (3 * Math.PI) / 2 ? "end" : "start";
          return (
            <g key={d.province}>
              <line
                x1={cx}
                y1={cy}
                x2={x2}
                y2={y2}
                stroke="var(--tel-border)"
                strokeWidth="1"
              />
              <text
                x={lx}
                y={ly}
                fontFamily="ui-monospace, monospace"
                fontSize="8"
                fill="var(--tel-text-faint)"
                textAnchor={ta}
                dominantBaseline="middle"
              >
                {d.province}
              </text>
            </g>
          );
        })}
        {/* 数据多边形 */}
        {data.length > 0 && (
          <polygon
            points={data
              .map((d, i) => {
                const angle = (-Math.PI / 2 + (i / n) * 2 * Math.PI) as number;
                const radius = (d.operationCount / max) * r;
                return `${cx + radius * Math.cos(angle)},${cy + radius * Math.sin(angle)}`;
              })
              .join(" ")}
            fill="var(--tel-cyan)"
            fillOpacity="0.18"
            stroke="var(--tel-cyan)"
            strokeWidth="1.5"
          />
        )}
        {/* 中心总数 */}
        <text
          x={cx}
          y={cy + 3}
          fontFamily="ui-monospace, monospace"
          fontSize="11"
          fontWeight="700"
          fill="var(--tel-text)"
          textAnchor="middle"
        >
          {total.toLocaleString("en-US")}
        </text>
      </svg>
      <p className="tel-label text-[0.6rem] text-center mt-1">
        省份 Top6 · 操作量雷达
      </p>
    </div>
  );
}
