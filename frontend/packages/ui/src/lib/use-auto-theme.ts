"use client";

import { useEffect, useState } from "react";

/**
 * Track the current theme by watching the <html> class list.
 * Works with next-themes (which toggles a `dark` class) and with
 * plain `prefers-color-scheme` via a manual `.dark` class.
 */
export function useAutoTheme(): "light" | "dark" {
  const [theme, setTheme] = useState<"light" | "dark">(() =>
    typeof document === "undefined" ||
    !document.documentElement.classList.contains("dark")
      ? "light"
      : "dark",
  );

  useEffect(() => {
    const update = () =>
      setTheme(document.documentElement.classList.contains("dark") ? "dark" : "light");
    const observer = new MutationObserver(update);
    observer.observe(document.documentElement, {
      attributes: true,
      attributeFilter: ["class"],
    });
    return () => observer.disconnect();
  }, []);

  return theme;
}
