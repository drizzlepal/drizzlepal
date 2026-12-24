"use client";

// 代码块语法高亮（纯增强）：正文 HTML 已由服务端渲染好，这里只在水合后把
// <pre><code class="language-xxx"> 的内容换成 highlight.js 的输出，并为每个代码块
// 添加右上角复制按钮。
//
// highlight.js/lib/common 约 110KB，按需 import：首屏先读纯文本，高亮晚一帧到
// 不影响阅读，却把这坨解析/执行挪出了首屏主线程预算。

import { useEffect } from "react";

const COPY_ICON = `
  <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
    <rect x="9" y="9" width="13" height="13" rx="2" ry="2"/>
    <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>
  </svg>
`;
const CHECK_ICON = `
  <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
    <polyline points="20 6 9 17 4 12"/>
  </svg>
`;

const BTN_BASE =
  "dp-code-copy absolute top-2 right-2 z-20 w-8 h-8 rounded-md flex items-center justify-center text-white transition-all opacity-0 group-hover:opacity-100 border border-white/10";

export function CodeHighlighter({ selector = ".markdown-body" }: { selector?: string }) {
  useEffect(() => {
    const roots = Array.from(document.querySelectorAll<HTMLElement>(selector));
    const blocks = roots.flatMap((root) =>
      Array.from(root.querySelectorAll<HTMLElement>('pre code[class*="language-"]')),
    );
    let cancelled = false;

    // 为每个代码块添加复制按钮
    blocks.forEach((codeEl) => {
      const preEl = codeEl.parentElement;
      if (!preEl || preEl.dataset.dpCopyAdded) return;
      preEl.dataset.dpCopyAdded = "true";

      preEl.style.position = "relative";
      preEl.classList.add("dp-code-block");

      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = `${BTN_BASE} bg-black/60`;
      btn.innerHTML = COPY_ICON;
      btn.title = "复制代码";
      btn.setAttribute("aria-label", "复制代码");

      preEl.appendChild(btn);

      btn.addEventListener("click", async (e) => {
        e.preventDefault();
        e.stopPropagation();
        const code = codeEl.textContent ?? "";
        try {
          await navigator.clipboard.writeText(code);

          // 切换为绿色勾图标
          btn.innerHTML = CHECK_ICON;
          btn.className = `${BTN_BASE} bg-emerald-500`;

          // 显示消息框提示
          const { toast } = await import("sonner");
          toast.success("复制成功", { duration: 3000 });

          setTimeout(() => {
            if (!cancelled) {
              btn.innerHTML = COPY_ICON;
              btn.className = `${BTN_BASE} bg-black/60`;
            }
          }, 3000);
        } catch {
          const { toast } = await import("sonner");
          toast.error("复制失败", { duration: 3000 });
        }
      });
    });

    if (blocks.length === 0) {
      return;
    }
    void import("highlight.js/lib/common")
      .then(({ default: hljs }) => {
        if (cancelled) return;
        blocks.forEach((el) => {
          const match = /language-(\S+)/.exec(el.className);
          const lang = match?.[1];
          if (lang && hljs.getLanguage(lang)) {
            try {
              el.innerHTML = hljs.highlight(el.textContent ?? "", { language: lang }).value;
              el.classList.add("hljs");
            } catch {
              el.classList.add("plain");
            }
          } else {
            el.classList.add("plain");
          }
        });
      })
      .catch(() => {
        blocks.forEach((el) => el.classList.add("plain"));
      });
    return () => {
      cancelled = true;
    };
  }, [selector]);

  return null;
}
