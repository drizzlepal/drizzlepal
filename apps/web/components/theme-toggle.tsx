"use client";

import * as React from "react";
import { ThemeToggle as GenericThemeToggle } from "@workspace/ui/components/theme-toggle";

export function ThemeToggle() {
  const [flipping, setFlipping] = React.useState(false);

  const handleToggle = React.useCallback(() => {
    setFlipping(true);
    setTimeout(() => setFlipping(false), 500);
  }, []);

  return (
    <GenericThemeToggle
      className={`theme-btn${flipping ? " flip" : ""}`}
      iconClassName="theme-icon-wrap"
      onToggle={handleToggle}
    />
  );
}
