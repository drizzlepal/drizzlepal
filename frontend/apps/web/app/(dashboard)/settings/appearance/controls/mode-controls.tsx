"use client";

import { Monitor, Moon, Sun } from "lucide-react";

import { Button } from "@workspace/ui/components/button";
import { Tooltip, TooltipContent, TooltipTrigger } from "@workspace/ui/components/tooltip";
import { useTheme } from "@workspace/ui/components/theme-provider";

import { Section, type ControlContext } from "./shared";

const MODE_OPTIONS = [
  { value: "light" as const, icon: Sun, label: "亮色" },
  { value: "dark" as const, icon: Moon, label: "暗色" },
  { value: "system" as const, icon: Monitor, label: "跟随系统" },
];

export function ModeControls({ controls }: { controls: ControlContext }) {
  const { theme, setTheme } = useTheme();

  const handleModeChange = (nextTheme: "light" | "dark" | "system") => {
    setTheme(nextTheme);
    controls.update((current) => ({
      ...current,
      enableSystemTheme: nextTheme === "system",
      defaultTheme: nextTheme === "light" ? "light" : "dark",
    }));
  };

  return (
    <Section title="外观模式">
      <div className="flex gap-1.5">
        {MODE_OPTIONS.map(({ value, icon: Icon, label }) => (
          <Tooltip key={value}>
            <TooltipTrigger asChild>
              <Button
                variant={theme === value ? "default" : "outline"}
                size="sm"
                onClick={() => handleModeChange(value)}
                className="flex-1"
              >
                <Icon className="size-4" />
                <span className="ml-1.5 text-xs">{label}</span>
              </Button>
            </TooltipTrigger>
            <TooltipContent>{label}</TooltipContent>
          </Tooltip>
        ))}
      </div>
    </Section>
  );
}