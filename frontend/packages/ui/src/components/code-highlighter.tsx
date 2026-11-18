"use client";

// 代码块语法高亮（纯增强）：正文 HTML 已由服务端渲染好，这里只在水合后把
// <pre><code class="language-xxx"> 的内容换成 highlight.js 的输出。
//
// highlight.js/lib/common 约 110KB，按需 import：首屏先读纯文本，高亮晚一帧到
// 不影响阅读，却把这坨解析/执行挪出了首屏主线程预算。

import { useEffect } from "react";

export function CodeHighlighter({ selector = ".markdown-body" }: { selector?: string }) {
  useEffect(() => {
    const roots = Array.from(document.querySelectorAll<HTMLElement>(selector));
    const blocks = roots.flatMap((root) =>
      Array.from(root.querySelectorAll<HTMLElement>('pre code[class*="language-"]')),
    );
    let cancelled = false;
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
