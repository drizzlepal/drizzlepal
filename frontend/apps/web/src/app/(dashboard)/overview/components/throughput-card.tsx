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
    <div className="tel-panel flex items-baseline justify-between gap-2 px-2.5 py-1.5">
      <span className="tel-label shrink-0">{label}</span>
      <span className={`tel-metric text-lg leading-none ${tone}`}>
        {value}
        <span className="tel-label ml-1 text-[0.55rem]">{unit}</span>
      </span>
    </div>
  );
}
