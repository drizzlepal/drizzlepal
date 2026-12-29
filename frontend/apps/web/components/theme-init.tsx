/**
 * 主题初始化脚本：在浏览器首帧绘制前解析并应用主题，消除刷新时的明暗跳变。
 *
 * 不能改为 React 客户端组件的 useLayoutEffect，否则要等 hydration 完成后才执行，
 * 会导致首帧 SSR 渲染的 <html> 主题类与客户端计算结果不一致，随后被修正，产生主题闪烁。
 *
 * 脚本在 <head> 中以 beforeInteractive 策略插入，在 React hydration 之前立即执行。
 * 逻辑：
 *   1. 优先读取 localStorage 中的 theme（light/dark/system）；
 *   2. 回落读取 <html data-session-theme>（服务端透传的 SSR 主题偏好）；
 *   3. 再回落缺省 "system"；
 *   4. 按实际明暗给 <html> 添加 .dark 类并设置 colorScheme；
 *   5. 写回 drizzlepal_theme / drizzlepal_theme_mode cookie，供下次 SSR 直接读取。
 */

export const THEME_INIT_SCRIPT = `(function() {
  try {
    var stored = localStorage.getItem("theme");
    var theme = (stored === "light" || stored === "dark" || stored === "system") ? stored : null;
    if (!theme) {
      var session = document.documentElement.getAttribute("data-session-theme");
      if (session === "light" || session === "dark" || session === "system") {
        theme = session;
      }
    }
    if (!theme) theme = "system";
    var isDark = theme === "dark" || (theme === "system" && window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches);
    var root = document.documentElement;
    root.classList.toggle("dark", !!isDark);
    root.style.colorScheme = isDark ? "dark" : "light";
    var cookieAttrs = "path=/; max-age=31536000; samesite=lax";
    document.cookie = "drizzlepal_theme=" + theme + "; " + cookieAttrs;
    document.cookie = "drizzlepal_theme_mode=" + (isDark ? "dark" : "light") + "; " + cookieAttrs;
  } catch (e) {}
})();`;
