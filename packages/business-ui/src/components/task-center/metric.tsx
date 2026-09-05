"use client";

import type { ComponentType } from "react";
import { Card, CardContent } from "@workspace/ui/components/card";

export function TaskCenterMetric({ icon: Icon, label, value, detail }: { icon: ComponentType<{ className?: string }>; label: string; value: string | number; detail: string }) {
  return <Card size="sm"><CardContent className="flex items-center gap-3 pt-4"><div className="ui-surface-inset flex size-10 shrink-0 items-center justify-center text-primary"><Icon className="size-5" /></div><div><div className="text-dp-xs text-muted-foreground">{label}</div><div className="text-dp-xl font-semibold">{value}</div><div className="text-dp-xs text-muted-foreground">{detail}</div></div></CardContent></Card>;
}
