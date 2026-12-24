import type { Metadata } from "next";

import localFont from "next/font/local";

import "@workspace/ui/globals.css";
import {
  PageLayout,
  PageLayoutHeader,
  PageLayoutFooter,
} from "@workspace/ui/components/page-layout";
import { AppPageBody } from "@/components/app-page-body";
import { Providers } from "@workspace/ui/components/providers";
import { Toaster } from "@workspace/ui/lib/sonner";
import type { Theme } from "@workspace/ui/components/theme-provider";
import { AuthProvider } from "@/components/auth-context";
import { AppearanceProvider } from "@/components/appearance-provider";
import { AppTopNav } from "@/components/app-top-nav";
import { SiteFooter } from "@/components/site-footer";
import {
  BRANDING_DEFAULTS,
  buildAppearanceCssVars,
  normalizeZoom,
  resolveAppearanceServerMode,
  resolveAppearanceThemePreference,
  resolveBranding,
  rootFontSizeForZoom,
  THEME_COOKIE,
  THEME_MODE_COOKIE,
  ZOOM_DEFAULT,
} from "@/lib/appearance";
import { resolveBrandingIcons } from "@/lib/server/branding-assets";
import { getAccessToken } from "@/lib/server/session";
import {
  fetchEffectiveAppearanceSetting,
  getAppearanceSettingFromCookie,
  getThemeCookieOverride,
} from "@/lib/server/appearance-session";

/**
 * 解析本次渲染的品牌图标（写入 <head> 的 favicon 链接）：
 * 1. 有登录态时以后端 ui.appearance 有效值为准（权威源，含 att: 附件引用）；
 * 2. 无登录态回落外观 cookie；
 * 3. att:<attachmentId> 引用凭 token 换 MinIO 预签名直链（1 小时有效，每次渲染重签）。
 *
 * 注意：不再用 generateMetadata 做这件事——Cache Components 下 generateMetadata 读 cookie
 * 会让所有路由被判为「元数据阻塞」。改为在布局里渲染 <link>，由 React 19 自动提升到 <head>。
 */
async function resolveBrandingForHead() {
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

// 根布局读取主题/外观 cookie（SSR 首帧主题一致性），必然阻塞渲染；
// Cache Components 下用 instant = false 允许该段阻塞，避免整站静态外壳校验失败。
export const instant = false;

// 站点元信息：静态导出。Cache Components 下 generateMetadata 读 cookie 会让每条路由
// 都被判定「元数据阻塞」，因此这里只给默认值；品牌标题/图标由 AppearanceProvider
// 在客户端按 ui.appearance.branding 覆盖（上传/修改后即时生效）。
// title.template：子路由各自的 metadata.title 会拼成「页面标题 · Drizzlepal」，
// 首页不设 title 时走 default（纯站点名）。
export const metadata: Metadata = {
  title: {
    default: BRANDING_DEFAULTS.title,
    template: `%s · ${BRANDING_DEFAULTS.title}`,
  },
  // 图标不放在 metadata：品牌图标需按用户/外观解析（含 att: 预签名），
  // 由布局内渲染的 <link> 提供（React 19 自动提升到 <head>）。
  manifest: "/site.webmanifest",
  description: BRANDING_DEFAULTS.description,
  robots: {
    index: true,
    follow: true,
    googleBot: {
      "max-video-preview": -1,
      "max-image-preview": "large",
      "max-snippet": -1,
    },
  },
};

// 字体自托管（SIL OFL 1.1，Geist 官方 latin 子集 woff2）：
// 构建环境通常无外网，next/font/google 会在 build 阶段请求 fonts.googleapis.com 失败，
// 因此改用 next/font/local + 仓库内字体文件；CJK 由 --dp-font-family 的 PingFang/雅黑 兜底。
const fontSans = localFont({
  src: "./fonts/geist-latin.woff2",
  variable: "--font-sans",
  weight: "100 900",
  display: "swap",
  fallback: ["system-ui", "PingFang SC", "Microsoft YaHei", "sans-serif"],
});

const fontMono = localFont({
  src: "./fonts/geist-mono-latin.woff2",
  variable: "--font-mono",
  weight: "100 900",
  display: "swap",
  // 代码字体只在代码块里用到，首页/文章列表不需要，因此不进首屏 preload。
  preload: false,
  fallback: ["ui-monospace", "SFMono-Regular", "Menlo", "monospace"],
});

export default async function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const appearance = await getAppearanceSettingFromCookie();
  const branding = await resolveBrandingForHead();
  // 主题 cookie 是 localStorage 的 SSR 镜像（theme-init 脚本首帧前写入）：
  // 顶部导航的主题切换只写 localStorage，外观 cookie 里的 defaultTheme 会滞后，
  // 因此主题偏好/明暗以主题 cookie 为先，避免 SSR 渲染出与客户端不一致的主题。
  const themeOverride = await getThemeCookieOverride();
  const themePreference = themeOverride?.pref
    ? (themeOverride.pref as Theme)
    : appearance
      ? (resolveAppearanceThemePreference(appearance) as Theme)
      : undefined;
  const serverTheme = themeOverride
    ? (themeOverride.mode ??
      (themeOverride.pref === "light" ? "light" : "dark"))
    : appearance
      ? resolveAppearanceServerMode(appearance)
      : undefined;
  // pref 显式传入：SSR 变量按客户端激活的偏好取色（含 system 模式集），
  // 与 AppearanceProvider 水合后的 buildAppearanceCssVars 调用完全一致。
  const appearanceVars = appearance && serverTheme
    ? buildAppearanceCssVars(appearance, serverTheme, themePreference)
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
      {/* 应用自带完整明暗主题（theme-init + ThemeProvider），禁用 Dark Reader 扩展：
          它在水合前注入 --darkreader-inline-* 变量与 data-darkreader-inline-* 属性，
          会在 body/svg 等元素上造成 hydration mismatch 报错。 */}
      <meta name="darkreader-lock" />
      {/* 品牌 favicon：React 19 会把 <link> 提升到 <head>；
          值按当前用户/外观解析（att: 引用已换成预签名直链）。 */}
      <link rel="icon" type="image/svg+xml" href={branding.icons.svg} />
      <link rel="icon" type="image/png" sizes="32x32" href={branding.icons.icon32} />
      <link rel="icon" type="image/png" sizes="16x16" href={branding.icons.icon16} />
      <link rel="shortcut icon" href={branding.icons.ico} />
      <link rel="apple-touch-icon" href={branding.icons.iconApple} />
      <body
        className={`${fontSans.variable} ${fontMono.variable} font-sans antialiased`}
        style={{
          background: "var(--bg)",
          color: "var(--text)",
          minHeight: "100vh",
        }}
      >
        {/* 主题初始化：同步内联脚本，在首帧绘制前解析并应用主题（消除刷新时明暗跳变）。
            解析结果写回主题 cookie（THEME_COOKIE/THEME_MODE_COOKIE），下次 SSR 直接
            渲染同一主题与外观变量；fallback 与 ThemeProvider 缺省一致（system）。 */}
        <script
          id="theme-init"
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
    if (!theme) theme = ${JSON.stringify(themePreference ?? "system")};
    var isDark =
      theme === "dark" ||
      (theme === "system" &&
        window.matchMedia &&
        window.matchMedia("(prefers-color-scheme: dark)").matches);
    var root = document.documentElement;
    root.classList.toggle("dark", !!isDark);
    root.style.colorScheme = isDark ? "dark" : "light";
    var cookieAttrs = "path=/; max-age=31536000; samesite=lax";
    document.cookie = "${THEME_COOKIE}=" + theme + "; " + cookieAttrs;
    document.cookie = "${THEME_MODE_COOKIE}=" + (isDark ? "dark" : "light") + "; " + cookieAttrs;
  } catch (e) {}
})();`,
          }}
        />
        <Providers themeProps={themePreference ? { defaultTheme: themePreference } : undefined}>
          <AuthProvider>
            <AppearanceProvider initialAppearance={appearance}>
              <PageLayout className="min-h-screen">
                <PageLayoutHeader className="sticky top-0 z-40">
                  <AppTopNav />
                </PageLayoutHeader>
                <AppPageBody>{children}</AppPageBody>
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
