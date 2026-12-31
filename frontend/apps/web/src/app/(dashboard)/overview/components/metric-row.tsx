"use client";

interface MetricRowProps {
  label: string;
  value: string | number;
}

export function MetricRow({ label, value }: MetricRowProps) {
  return (
    <div className="flex items-baseline justify-between gap-3">
      <span className="tel-label">{label}</span>
      <span className="tel-mono truncate text-xs text-tel-text">{value}</span>
    </div>
  );
}
