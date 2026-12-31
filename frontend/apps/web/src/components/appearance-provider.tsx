"use client";

import * as React from "react";

import { useTheme } from "@workspace/ui/components/theme-provider";
import { useAuth } from "@/components/auth-context";

import {
  APPEARANCE_VAR_NAMES,
  BRANDING_DEFAULTS,
  buildAppearanceCssVars,
  normalizeZoom,
  rootFontSizeForZoom,
  resolveBranding,
  THEME_COOKIE,
  THEME_MODE_COOKIE,
  toAppearanceSetting,
  type AppearanceSetting,
  ZOOM_DEFAULT,
} from "@/lib/models/appearance";

interface AppearanceContextValue {
  appearance: AppearanceSetting | null;
  /** 应用外观（会持久化到后端 + cookie） */
  setAppearance: (setting: AppearanceSetting | null) => void;
  /** 仅应用外观（如登录后拉取远端设置），不触发持久化 */
  applyAppearance: (setting: AppearanceSetting | null) => void;
}

const AppearanceContext = React.createContext<AppearanceContextValue | undefined>(undefined);

export function AppearanceProvider({
  children,
  initialAppearance,
}: {
  children: React.ReactNode;
  initialAppearance: AppearanceSetting | null;
}) {
  const { theme, resolvedTheme } = useTheme();
  const { user } = useAuth();
  const [appearance, setAppearanceState] = React.useState<AppearanceSetting | null>(initialAppearance);
  const persistTimerRef = React.useRef<number | null>(null);

  React.useEffect(() => {
    const root = document.documentElement;

    // 主题 cookie 实时镜像：theme-init 脚本只在页面加载时写一次 cookie，
    // 顶部导航切换主题只写 localStorage —— 切换后的首次刷新 SSR 会读到过期
    // 主题 cookie，渲染出相反的明暗与浅色变量导致闪白。这里在主题变化时
    // 立即同步偏好与预解析明暗，格式与 theme-init 脚本一致。
    const cookieAttrs = "path=/; max-age=31536000; samesite=lax";
    document.cookie = `${THEME_COOKIE}=${theme}; ${cookieAttrs}`;
    document.cookie = `${THEME_MODE_COOKIE}=${resolvedTheme}; ${cookieAttrs}`;

    if (!appearance) {
      delete root.dataset.sessionTheme;
      root.style.removeProperty("font-size");
      APPEARANCE_VAR_NAMES.forEach((name) => {
        root.style.removeProperty(name);
      });
      return;
    }

    root.dataset.sessionTheme = theme;
    // 缩放比例：改根节点 font-size（rem 基准），全局 rem 尺寸随之缩放
    const zoom = normalizeZoom(appearance.zoom);
    if (zoom === ZOOM_DEFAULT) {
      root.style.removeProperty("font-size");
    } else {
      root.style.fontSize = rootFontSizeForZoom(zoom);
    }
    const actualTheme = resolvedTheme === "light" ? "light" : "dark";
    const vars = buildAppearanceCssVars(appearance, actualTheme, actualTheme);
    Object.entries(vars).forEach(([key, value]) => {
      root.style.setProperty(key, value);
    });
  }, [appearance, resolvedTheme, theme]);

  // 品牌图标客户端应用：外观记录中的图标（含上传的 data URL）即时写入 <link>，
  // 上传后无需刷新即可在浏览器标签页生效；SSR 首屏则由 generateMetadata 按瘦 cookie 渲染。
  React.useEffect(() => {
    const branding = resolveBranding(appearance);
    const apply = (selector: string, href: string) => {
      // att:<attachmentId> 是内容附件引用，需服务端换预签名直链后才可加载
      if (!href || href.startsWith("att:")) return;
      document.head.querySelectorAll<HTMLLinkElement>(selector).forEach((link) => {
        link.href = href;
      });
    };
    apply('link[rel="icon"][type="image/svg+xml"]', branding.icons.svg);
    apply('link[rel="icon"][sizes="32x32"]', branding.icons.icon32);
    apply('link[rel="icon"][sizes="16x16"]', branding.icons.icon16);
    apply('link[rel="shortcut icon"]', branding.icons.ico);
    apply('link[rel="apple-touch-icon"]', branding.icons.iconApple);
  }, [appearance]);

  // 标签页标题：品牌站点名作为后缀与页面标题组合（SSR 模板为「页面标题 · Drizzlepal」），
  // 而不是整体覆盖——否则会抹掉各路由通过 metadata 设置的页面标题。
  // 监听 <title> 变化：客户端导航时 Next.js 会写入静态模板标题，这里把后缀
  // 重新替换为当前品牌站点名（上传/修改品牌后即时生效，导航后也不丢失）。
  React.useEffect(() => {
    const branding = resolveBranding(appearance);
    if (!branding.title) return;
    const titleEl = document.head.querySelector("title");
    if (!titleEl) return;
    const SEP = " · ";
    const compose = () => {
      const current = titleEl.textContent ?? "";
      const idx = current.lastIndexOf(SEP);
      // 去掉现有站点后缀，保留页面部分；纯站点名（首页）视为无页面部分
      let pagePart = idx > 0 ? current.slice(0, idx) : "";
      if (
        !pagePart &&
        current !== branding.title &&
        current !== BRANDING_DEFAULTS.title
      ) {
        pagePart = current;
      }
      const next = pagePart ? `${pagePart}${SEP}${branding.title}` : branding.title;
      // 幂等：仅在实际变化时写入，避免 observer 自触发造成循环
      if (next !== current) document.title = next;
    };
    compose();
    const observer = new MutationObserver(compose);
    observer.observe(titleEl, { childList: true });
    return () => observer.disconnect();
  }, [appearance]);

  React.useEffect(() => {
    return () => {
      if (persistTimerRef.current !== null) {
        window.clearTimeout(persistTimerRef.current);
      }
    };
  }, []);

  // 登录/登出时重新拉取并应用用户个性外观设置，避免需手动刷新页面。
  React.useEffect(() => {
    const applyAfterAuthChange = async () => {
      if (user) {
        try {
          const res = await fetch("/api/session/appearance", { cache: "no-store" });
          if (res.ok) {
            const json = await res.json();
            if (json.success) {
              setAppearanceState(toAppearanceSetting(json.data));
            }
          } else {
            setAppearanceState(null);
          }
        } catch {
          setAppearanceState(null);
        }
      } else {
        setAppearanceState(null);
      }
    };
    applyAfterAuthChange();
  }, [user]);

  const applyAppearance = React.useCallback((setting: AppearanceSetting | null) => {
    setAppearanceState(toAppearanceSetting(setting));
  }, []);

  const setAppearance = React.useCallback((setting: AppearanceSetting | null) => {
    const normalized = toAppearanceSetting(setting);
    setAppearanceState(normalized);

    // 持久化：写入后端用户设置并刷新 drizzlepal_appearance cookie（SSR 直读）。
    // 控件连续调整时用尾部防抖合并请求；未登录时后端返回 401，静默忽略（仅会话内生效）。
    if (persistTimerRef.current !== null) {
      window.clearTimeout(persistTimerRef.current);
    }
    persistTimerRef.current = window.setTimeout(() => {
      persistTimerRef.current = null;
      void fetch("/api/session/appearance", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(normalized ?? null),
      }).catch(() => {
        // 网络失败时保留本地会话内的设置，不打断交互
      });
    }, 800);
  }, []);

  const value = React.useMemo(
    () => ({ appearance, setAppearance, applyAppearance }),
    [appearance, setAppearance, applyAppearance],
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
