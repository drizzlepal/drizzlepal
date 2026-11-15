"use client";

interface HealthLevelRowProps {
  level: string;
  count: number;
  tone: string;
}

export function HealthLevelRow({
  level,
  count,
  tone,
}: HealthLevelRowProps) {
  return (
    <div className="flex items-baseline justify-between gap-2">
      <span className="tel-label">{level}</span>
      <span className={`tel-mono text-xs ${tone}`}>{count}</span>
    </div>
  );
}
