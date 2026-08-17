"use client";

import * as React from "react";

import { useTheme } from "@workspace/ui/components/theme-provider";

import {
  APPEARANCE_VAR_NAMES,
  buildAppearanceCssVars,
  resolveAppearanceThemePreference,
  toAppearanceSetting,
  type AppearanceSetting,
} from "@/lib/appearance";

interface AppearanceContextValue {
  appearance: AppearanceSetting | null;
  setAppearance: (setting: AppearanceSetting | null) => void;
}

const AppearanceContext = React.createContext<AppearanceContextValue | undefined>(undefined);

export function AppearanceProvider({
  children,
  initialAppearance,
}: {
  children: React.ReactNode;
  initialAppearance: AppearanceSetting | null;
}) {
  const { resolvedTheme } = useTheme();
  const [appearance, setAppearanceState] = React.useState<AppearanceSetting | null>(initialAppearance);

  React.useEffect(() => {
    const root = document.documentElement;

    if (!appearance) {
      delete root.dataset.sessionTheme;
      APPEARANCE_VAR_NAMES.forEach((name) => {
        root.style.removeProperty(name);
      });
      return;
    }

    root.dataset.sessionTheme = resolveAppearanceThemePreference(appearance);
    const vars = buildAppearanceCssVars(
      appearance,
      resolvedTheme === "light" ? "light" : "dark",
    );
    Object.entries(vars).forEach(([key, value]) => {
      root.style.setProperty(key, value);
    });
  }, [appearance, resolvedTheme]);

  const setAppearance = React.useCallback(
    (setting: AppearanceSetting | null) => setAppearanceState(toAppearanceSetting(setting)),
    [],
  );

  const value = React.useMemo(
    () => ({ appearance, setAppearance }),
    [appearance, setAppearance],
  );

  return <AppearanceContext.Provider value={value}>{children}</AppearanceContext.Provider>;
}

export function useAppearance() {
  const context = React.useContext(AppearanceContext);
  if (!context) {
    throw new Error("useAppearance must be used within an AppearanceProvider");
  }
  return context;
}
