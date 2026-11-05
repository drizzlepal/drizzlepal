import type { Metadata } from "next";

import Script from "next/script";
import { Geist, Geist_Mono } from "next/font/google";

import "@workspace/ui/globals.css";
import {
  PageLayout,
  PageLayoutBody,
  PageLayoutHeader,
  PageLayoutFooter,
} from "@workspace/ui/components/page-layout";
import { Providers } from "@workspace/ui/components/providers";
import { Toaster } from "@workspace/ui/lib/sonner";
import type { Theme } from "@workspace/ui/components/theme-provider";
import { AuthProvider } from "@/components/auth-context";
import { AppearanceProvider } from "@/components/appearance-provider";
import { AppTopNav } from "@/components/app-top-nav";
import { SiteFooter } from "@/components/site-footer";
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
import {
  fetchEffectiveAppearanceSetting,
  getAppearanceSettingFromCookie,
} from "@/lib/server/appearance-session";

/**
 * 解析本次渲染使用的品牌配置：
 * 1. 有登录态时以后端 ui.appearance 有效值为准（权威源，含 att: 附件引用）；
 * 2. 无登录态回落外观 cookie（匿名 SSR 只能拿到 cookie 里的站内路径图标）；
 * 3. att:<attachmentId> 引用凭 token 换 MinIO 预签名直链（1 小时有效，每次渲染重签）。
 */
async function resolveBrandingForMetadata() {
  const token = await getAccessToken();
  const fromCookie = await getAppearanceSettingFromCookie();
  const source = token
    ? ((await fetchEffectiveAppearanceSetting(token).catch(() => null)) ?? fromCookie)
    : fromCookie;
  const branding = resolveBranding(source);
  const hasRef = Object.values(branding.icons).some((value) => value.startsWith("att:"));
  if (!token || !hasRef) return branding;
  const resolved = await resolveBrandingIcons(branding.icons).catch(() => ({}));
  return { ...branding, icons: { ...branding.icons, ...resolved } };
}

// 网页标题与各尺寸图标可在「外观设置 → 品牌与标题」中配置（ui.appearance.branding），
// SSR 动态生成；未配置的字段回落内置默认。
export async function generateMetadata(): Promise<Metadata> {
  const branding = await resolveBrandingForMetadata();
  return {
    title: branding.title,
    icons: {
      icon: [
        { url: branding.icons.svg, type: "image/svg+xml" },
        { url: branding.icons.icon32, sizes: "32x32", type: "image/png" },
        { url: branding.icons.icon16, sizes: "16x16", type: "image/png" },
      ],
      shortcut: branding.icons.ico,
      apple: branding.icons.iconApple,
    },
    manifest: "/site.webmanifest",
    description: branding.description || "DrizzlePal — 内容分享与工具分享平台，提供内容发布、实用工具导航与站点运营大屏能力。",
    robots: {
      index: true,
      follow: true,
      googleBot: {
        index: true,
        follow: true,
        "max-video-preview": -1,
        "max-image-preview": "large",
        "max-snippet": -1,
      },
    },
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
        <Script
          id="theme-init"
          strategy="afterInteractive"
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
          <AuthProvider>
            <AppearanceProvider initialAppearance={appearance}>
              <PageLayout className="min-h-screen">
                <PageLayoutHeader>
                  <AppTopNav />
                </PageLayoutHeader>
                <PageLayoutBody>{children}</PageLayoutBody>
                <PageLayoutFooter>
                  <SiteFooter />
                </PageLayoutFooter>
              </PageLayout>
              <Toaster />
            </AppearanceProvider>
          </AuthProvider>
        </Providers>
      </body>
    </html>
  );
}
