import { describe, expect, it } from "vitest";

import { toAppearanceSetting } from "@/lib/models/appearance";

describe("appearance per-mode token migration", () => {
  const legacy = {
    defaultTheme: "dark",
    enableSystemTheme: false,
    tokens: {
      base: {
        primary: { light: "rgba(59, 130, 246, 1)", dark: "rgba(96, 165, 250, 1)" },
        card: { light: "rgba(255,255,255,0.74)", dark: "rgba(28,28,30,0.72)" },
        sidebar: {
          background: { light: "rgba(255,255,255,0.72)", dark: "rgba(28,28,30,0.74)" },
        },
      },
      brand: {
        mint: { light: "#eef7ff", dark: "#102134" },
        text: "#123456",
      },
      shadow: { preset: "soft", intensity: 1 },
    },
  };

  it("migrates legacy pairs into three mode sets", () => {
    const migrated = toAppearanceSetting(legacy);
    expect(migrated).not.toBeNull();
    const tokens = migrated?.tokens as Record<string, unknown>;
    expect(tokens.base).toBeUndefined();
    expect(tokens.brand).toBeUndefined();
    const modes = tokens.modes as unknown as Record<
      string,
      Record<string, Record<string, unknown>>
    >;
    const read = (mode: string, group: string, key: string) => modes[mode]?.[group]?.[key];
    expect(read("light", "base", "primary")).toBe("rgba(59, 130, 246, 1)");
    expect(read("dark", "base", "primary")).toBe("rgba(96, 165, 250, 1)");
    expect(read("system", "base", "primary")).toEqual({
      light: "rgba(59, 130, 246, 1)",
      dark: "rgba(96, 165, 250, 1)",
    });
    expect(read("light", "base", "sidebar")).toEqual({ background: "rgba(255,255,255,0.72)" });
    expect(read("light", "brand", "mint")).toBe("#eef7ff");
    expect(read("dark", "brand", "mint")).toBe("#102134");
    expect(tokens.shadow).toEqual({ preset: "soft", intensity: 1 });
  });

  it("keeps deprecated tokens intact when already in modes shape", () => {
    const done = {
      defaultTheme: "dark",
      enableSystemTheme: false,
      tokens: {
        modes: { light: { base: { primary: "#112233" } } },
        shadow: { preset: "subtle", intensity: 0.5 },
      },
    };
    const migrated = toAppearanceSetting(done);
    expect(migrated?.tokens).toStrictEqual(done.tokens);
  });
});