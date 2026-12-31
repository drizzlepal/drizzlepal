"use client";

interface HealthRingProps {
  percentage: number | null;
}

export function HealthRing({ percentage }: HealthRingProps) {
  const value = percentage ?? 0;
  const stroke =
    percentage === null
      ? "var(--tel-border)"
      : value >= 95
        ? "var(--tel-emerald)"
        : value >= 80
          ? "var(--tel-cyan)"
          : "var(--tel-amber)";
  return (
    <div className="relative size-24 shrink-0">
      <svg viewBox="0 0 36 36" className="size-full -rotate-90">
        <circle
          cx="18"
          cy="18"
          r="15.9155"
          fill="none"
          stroke="var(--tel-border)"
          strokeWidth="2.5"
        />
        <circle
          cx="18"
          cy="18"
          r="15.9155"
          fill="none"
          stroke={stroke}
          strokeWidth="2.5"
          strokeLinecap="butt"
          pathLength={100}
          strokeDasharray={`${value} 100`}
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <span className="tel-metric text-2xl text-tel-text">
          {percentage === null ? "--" : `${value}%`}
        </span>
        <span className="tel-label">SUCCESS</span>
      </div>
    </div>
  );
}
