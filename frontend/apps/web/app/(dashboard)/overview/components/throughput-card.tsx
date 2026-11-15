"use client";

interface ThroughputCardProps {
  label: string;
  value: string;
  unit: string;
  tone: string;
}

export function ThroughputCard({
  label,
  value,
  unit,
  tone,
}: ThroughputCardProps) {
  return (
    <div className="tel-panel p-3">
      <span className="tel-label">{label}</span>
      <div className={`tel-metric text-2xl leading-none ${tone}`}>{value}</div>
      <span className="tel-label text-[0.6rem]">{unit}</span>
    </div>
  );
}
