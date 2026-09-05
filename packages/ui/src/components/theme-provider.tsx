"use client"

import * as React from "react"

export type Theme = "light" | "dark" | "system"

interface ThemeContextValue {
  theme: Theme
  resolvedTheme: "light" | "dark"
  setTheme: (theme: Theme) => void
}

const ThemeContext = React.createContext<ThemeContextValue | undefined>(undefined)

function getSystemTheme() {
  if (typeof window === "undefined") return "dark" as const
  return window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light"
}

function readStoredTheme(): Theme | null {
  if (typeof window === "undefined") return null
  try {
    const value = window.localStorage.getItem("theme")
    return value === "light" || value === "dark" || value === "system" ? value : null
  } catch {
    return null
  }
}

function readSessionTheme(): Theme | null {
  if (typeof document === "undefined") return null
  const value = document.documentElement.dataset.sessionTheme
  return value === "light" || value === "dark" || value === "system" ? value : null
}

interface ThemeProviderProps {
  children: React.ReactNode
  defaultTheme?: Theme
  enableSystem?: boolean
  disableTransitionOnChange?: boolean
  enableColorScheme?: boolean
}

export function ThemeProvider({
  children,
  defaultTheme = "dark",
  enableSystem = true,
  disableTransitionOnChange = true,
  enableColorScheme = true,
}: ThemeProviderProps) {
  const [theme, setThemeState] = React.useState<Theme>(() => {
    if (typeof window === "undefined") return defaultTheme
    // The user's last chosen preference (localStorage, kept in sync whenever
    // they toggle) drives both the rendered scheme and the active per-mode
    // token set. The session/SSR theme (from the saved appearance cookie) is
    // only the fallback for first load / fresh browsers.
    return readStoredTheme() ?? readSessionTheme() ?? defaultTheme
  })
  const [systemTheme, setSystemTheme] = React.useState<"light" | "dark">(getSystemTheme())

  React.useEffect(() => {
    const media = window.matchMedia("(prefers-color-scheme: dark)")
    const update = () => setSystemTheme(media.matches ? "dark" : "light")

    update()
    media.addEventListener?.("change", update)

    return () => media.removeEventListener?.("change", update)
  }, [])

  const resolvedTheme: "light" | "dark" =
    theme === "system" && enableSystem
      ? systemTheme
      : theme === "system"
        ? defaultTheme === "light"
          ? "light"
          : "dark"
        : theme

  React.useEffect(() => {
    const root = document.documentElement
    const previousTransition = root.style.transition

    if (disableTransitionOnChange) root.style.transition = "none"

    root.classList.toggle("dark", resolvedTheme === "dark")
    if (enableColorScheme) root.style.colorScheme = resolvedTheme

    window.localStorage.setItem("theme", theme)

    if (disableTransitionOnChange) {
      requestAnimationFrame(() => {
        root.style.transition = previousTransition
      })
    }
  }, [disableTransitionOnChange, enableColorScheme, resolvedTheme, theme])

  const setTheme = React.useCallback((nextTheme: Theme) => setThemeState(nextTheme), [])

  const value = React.useMemo(() => ({ theme, resolvedTheme, setTheme }), [theme, resolvedTheme, setTheme])

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>
}

export function useTheme() {
  const context = React.useContext(ThemeContext)
  if (!context) throw new Error("useTheme must be used within a ThemeProvider")
  return context
}
