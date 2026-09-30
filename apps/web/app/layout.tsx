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
import { resolveBranding } from "@/lib/appearance";
import { resolveBrandingIcons } from "@/lib/server/branding-assets";
import { getAccessToken } from "@/lib/server/session";
import { getAppearanceSettingFromCookie } from "@/lib/server/appearance-session";

// 网页标题与各尺寸图标可在「外观设置 → 品牌与标题」中配置（ui.appearance.branding），
// SSR 读取外观 cookie 动态生成；未配置的字段回落内置默认。
export async function generateMetadata(): Promise<Metadata> {
  const appearance = await getAppearanceSettingFromCookie();
  const branding = resolveBranding(appearance);
  // 上传图标（att:<attachmentId> 引用）需要服务端凭据换预签名直链；匿名渲染回落内置图标
  const token = await getAccessToken();
  let icons = branding.icons;
  if (token && Object.values(icons).some((v) => v.startsWith('att:'))) {
    try {
      icons = { ...icons, ...(await resolveBrandingIcons(icons)) };
    } catch {
      // 解析失败回落默认图标
    }
  }
  return {
    title: branding.title,
    icons: {
      icon: [
        { url: icons.svg, type: "image/svg+xml" },
        { url: icons.icon32, sizes: "32x32", type: "image/png" },
        { url: icons.icon16, sizes: "16x16", type: "image/png" },
      ],
      shortcut: icons.ico,
      apple: icons.iconApple,
    },
    manifest: "/site.webmanifest",
  };
}

const fontSans = Geist({
  subsets: ["latin"],
  variable: "--font-sans",
});

const fontMono = Geist_Mono({
  subsets: ["latin"],
  variable: "--font-mono",
});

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
