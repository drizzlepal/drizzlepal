"use client";

import { Button } from "@workspace/ui/components/button";

import { normalizeZoom, ZOOM_LEVELS } from "@/lib/models/appearance";

import { Section, type ControlContext } from "./shared";

export function ScaleControls({ controls }: { controls: ControlContext }) {
  const zoom = normalizeZoom(controls.appearance.zoom);

  return (
    <Section title="缩放比例" hint="根节点 rem 基准">
      <div className="flex gap-1.5">
        {ZOOM_LEVELS.map((level) => (
          <Button
            key={level}
            variant={zoom === level ? "default" : "outline"}
            size="sm"
            onClick={() => controls.update((current) => ({ ...current, zoom: level }))}
            className="flex-1 px-0 text-[0.6875rem] tabular-nums"
          >
            {Math.round(level * 100)}%
          </Button>
        ))}
      </div>
    </Section>
  );
}
