import type { Metadata } from "next";

import { Geist, Geist_Mono } from "next/font/google";

import "@workspace/ui/globals.css";
import {
  PageLayout,
  PageLayoutBody,
} from "@workspace/ui/components/page-layout";
import { Providers } from "@workspace/ui/components/providers";
import { Toaster } from "@workspace/ui/lib/sonner";
import type { Theme } from "@workspace/ui/components/theme-provider";
import { AuthProvider } from "@/components/auth-context";
import { AppearanceProvider } from "@/components/appearance-provider";
import {
  buildAppearanceCssVars,
  normalizeZoom,
  resolveAppearanceServerMode,
  resolveAppearanceThemePreference,
  rootFontSizeForZoom,
  ZOOM_DEFAULT,
} from "@/lib/appearance";
import { getAppearanceSettingFromCookie } from "@/lib/server/appearance-session";

const fontSans = Geist({
  subsets: ["latin"],
  variable: "--font-sans",
});

const fontMono = Geist_Mono({
  subsets: ["latin"],
  variable: "--font-mono",
});

export const metadata: Metadata = {
  title: "Drizzlepal",
  icons: {
    icon: [
      { url: "/favicon.svg", type: "image/svg+xml" },
      { url: "/favicon-32x32.png", sizes: "32x32", type: "image/png" },
      { url: "/favicon-16x16.png", sizes: "16x16", type: "image/png" },
    ],
    shortcut: "/favicon.ico",
    apple: "/apple-touch-icon.png",
  },
  manifest: "/site.webmanifest",
};

export default async function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const appearance = await getAppearanceSettingFromCookie();
  const themePreference = appearance
    ? (resolveAppearanceThemePreference(appearance) as Theme)
    : undefined;
  const serverTheme = appearance ? resolveAppearanceServerMode(appearance) : undefined;
  const appearanceVars = appearance && serverTheme
    ? buildAppearanceCssVars(appearance, serverTheme)
    : {};
  const zoom = appearance ? normalizeZoom(appearance.zoom) : ZOOM_DEFAULT;
  const rootFontSize = zoom !== ZOOM_DEFAULT ? rootFontSizeForZoom(zoom) : undefined;

  return (
    <html
      lang="zh-CN"
      suppressHydrationWarning
      className={serverTheme === "dark" ? "dark" : undefined}
      data-session-theme={themePreference}
      style={{ ...appearanceVars, fontSize: rootFontSize } as React.CSSProperties}
    >
      <body
        className={`${fontSans.variable} ${fontMono.variable} font-sans antialiased`}
        style={{
          background: "var(--bg)",
          color: "var(--text)",
          minHeight: "100vh",
        }}
      >
        <script
          dangerouslySetInnerHTML={{
            __html: `(function () {
  try {
    var stored = localStorage.getItem("theme");
    var theme =
      stored === "light" || stored === "dark" || stored === "system"
        ? stored
        : null;
    if (!theme) {
      var session = document.documentElement.getAttribute("data-session-theme");
      if (session === "light" || session === "dark" || session === "system") {
        theme = session;
      }
    }
    if (!theme) theme = ${JSON.stringify(themePreference ?? "dark")};
    var isDark =
      theme === "dark" ||
      (theme === "system" &&
        window.matchMedia &&
        window.matchMedia("(prefers-color-scheme: dark)").matches);
    var root = document.documentElement;
    root.classList.toggle("dark", !!isDark);
    root.style.colorScheme = isDark ? "dark" : "light";
  } catch (e) {}
})();`,
          }}
        />
        <Providers themeProps={themePreference ? { defaultTheme: themePreference } : undefined}>
          <AppearanceProvider initialAppearance={appearance}>
            <PageLayout className="min-h-screen">
              <PageLayoutBody>
                <AuthProvider>{children}</AuthProvider>
              </PageLayoutBody>
            </PageLayout>
            <Toaster />
          </AppearanceProvider>
        </Providers>
      </body>
    </html>
  );
}
