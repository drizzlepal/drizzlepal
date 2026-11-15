"use client";

interface FilterChipProps {
  active: boolean;
  label: string;
  onClick: () => void;
}

export function FilterChip({ active, label, onClick }: FilterChipProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`tel-mono border px-2 py-0.5 text-xs transition-colors ${
        active
          ? "border-tel-cyan bg-tel-cyan/15 text-tel-cyan"
          : "border-tel-border text-tel-muted hover:border-tel-border-tinted hover:text-tel-cyan"
      }`}
    >
      {label}
    </button>
  );
}
