"use client";

import { useEffect, useRef, useState } from "react";
import "reveal.js/dist/reveal.css";
import "reveal.js/dist/theme/black.css";
import hljs from "highlight.js/lib/core";
import javascript from "highlight.js/lib/languages/javascript";
import typescript from "highlight.js/lib/languages/typescript";
import python from "highlight.js/lib/languages/python";
import java from "highlight.js/lib/languages/java";
import css from "highlight.js/lib/languages/css";
import xml from "highlight.js/lib/languages/xml";
import json from "highlight.js/lib/languages/json";
import yaml from "highlight.js/lib/languages/yaml";
import bash from "highlight.js/lib/languages/bash";
import sql from "highlight.js/lib/languages/sql";
import markdown from "highlight.js/lib/languages/markdown";
import type { ComponentType } from "react";
import type { SlideData, SlideLayout } from "../lib/markdown-parser";

hljs.registerLanguage("javascript", javascript);
hljs.registerLanguage("js", javascript);
hljs.registerLanguage("typescript", typescript);
hljs.registerLanguage("ts", typescript);
hljs.registerLanguage("python", python);
hljs.registerLanguage("java", java);
hljs.registerLanguage("css", css);
hljs.registerLanguage("html", xml);
hljs.registerLanguage("xml", xml);
hljs.registerLanguage("json", json);
hljs.registerLanguage("yaml", yaml);
hljs.registerLanguage("yml", yaml);
hljs.registerLanguage("bash", bash);
hljs.registerLanguage("sh", bash);
hljs.registerLanguage("sql", sql);
hljs.registerLanguage("markdown", markdown);
hljs.registerLanguage("md", markdown);

interface SlideDeckProps {
  slides: SlideData[];
  theme?: "black" | "white" | "league" | "beige" | "night";
  transition?: "none" | "fade" | "slide" | "concave" | "zoom" | "convex";
}

interface RevealInstance {
  initialize(): Promise<void>;
  destroy(): void;
  sync(): void;
  getIndices(): { h: number; v: number };
  getSlidePastCount(): number;
  getTotalSlides(): number;
  next(): boolean;
  prev(): boolean;
  slide(h: number, v?: number, f?: number): boolean;
  on(event: string, listener: () => void): void;
}

const layoutComponents: Record<
  SlideLayout,
  ComponentType<{ content: string; image?: string }>
> = {
  title: ({ content }) => (
    <div className="flex flex-col items-center justify-center h-full text-center">
      <div
        className="prose prose-invert prose-lg max-w-none"
        dangerouslySetInnerHTML={{ __html: content }}
      />
    </div>
  ),
  center: ({ content }) => (
    <div className="flex flex-col items-center justify-center h-full text-center">
      <div
        className="prose prose-invert prose-lg max-w-none"
        dangerouslySetInnerHTML={{ __html: content }}
      />
    </div>
  ),
  "two-column": ({ content }) => {
    const parts = content.split(/(?=^##\s)/m);
    return (
      <div className="grid grid-cols-2 gap-8 h-full items-center">
        {parts.map((part, i) => (
          <div
            key={i}
            className="prose prose-invert prose-lg max-w-none"
            dangerouslySetInnerHTML={{ __html: part }}
          />
        ))}
      </div>
    );
  },
  "image-left": ({ content, image }) => (
    <div className="flex gap-8 h-full items-center">
      {image && (
        <div className="w-2/5">
          <img src={image} alt="" className="max-w-full rounded-dp-surface" />
        </div>
      )}
      <div className="w-3/5 prose prose-invert prose-lg max-w-none">
        <div dangerouslySetInnerHTML={{ __html: content }} />
      </div>
    </div>
  ),
  "image-right": ({ content, image }) => (
    <div className="flex gap-8 h-full items-center">
      <div className="w-3/5 prose prose-invert prose-lg max-w-none">
        <div dangerouslySetInnerHTML={{ __html: content }} />
      </div>
      {image && (
        <div className="w-2/5">
          <img src={image} alt="" className="max-w-full rounded-dp-surface" />
        </div>
      )}
    </div>
  ),
  list: ({ content }) => (
    <div className="flex flex-col items-center justify-center h-full">
      <div
        className="prose prose-invert prose-xl max-w-none text-center"
        dangerouslySetInnerHTML={{ __html: content }}
      />
    </div>
  ),
};

function processContent(content: string): string {
  let result = content;

  result = result.replace(/```(\w*)\n([\s\S]*?)```/g, (_, lang, code) => {
    const highlighted = lang
      ? hljs.highlight(code.trim(), { language: lang }).value
      : code.trim();
    return `<pre><code class="hljs language-${lang}">${highlighted}</code></pre>`;
  });

  result = result.replace(/`([^`]+)`/g, '<code class="hljs-inline">$1</code>');
  result = result.replace(/\*\*\*(.+?)\*\*\*/g, "<strong><em>$1</em></strong>");
  result = result.replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>");
  result = result.replace(/\*(.+?)\*/g, "<em>$1</em>");

  return result;
}

export function SlideDeck({
  slides,
  theme = "black",
  transition = "slide",
}: SlideDeckProps) {
  const deckRef = useRef<RevealInstance | null>(null);
  const containerRef = useRef<HTMLDivElement>(null);
  const [mounted, setMounted] = useState(false);

  useEffect(() => {
    setMounted(true);
  }, []);

  useEffect(() => {
    if (!mounted || !containerRef.current || slides.length === 0) return;

    const container = containerRef.current;

    const initReveal = async () => {
      const RevealModule = await import("reveal.js");
      const Reveal = RevealModule.default as unknown as new (
        element: HTMLElement,
        options: Record<string, unknown>,
      ) => RevealInstance;
      const Highlight = (await import("reveal.js/plugin/highlight/highlight"))
        .default as unknown;
      const Markdown = (await import("reveal.js/plugin/markdown/markdown"))
        .default as unknown;

      if (deckRef.current) {
        deckRef.current.destroy();
      }

      const deck = new Reveal(container, {
        hash: true,
        slideNumber: true,
        progress: true,
        center: true,
        transition,
        theme:
          theme === "black" || theme === "night"
            ? "black"
            : theme === "white"
              ? "white"
              : theme,
        plugins: [Markdown, Highlight],
        markdown: {
          gfm: true,
          breaks: true,
        },
      });

      deck.initialize().then(() => {
        deckRef.current = deck;
      });
    };

    initReveal();

    return () => {
      if (deckRef.current) {
        deckRef.current.destroy();
        deckRef.current = null;
      }
    };
  }, [slides, theme, transition, mounted]);

  if (!mounted) {
    return (
      <div className="ui-media-canvas w-full h-screen flex items-center justify-center">
        <div className="text-xl">Loading slides...</div>
      </div>
    );
  }

  return (
    <div className="reveal w-full h-screen" ref={containerRef}>
      <div className="slides">
        {slides.map((slide) => {
          const LayoutComponent =
            layoutComponents[slide.layout] || layoutComponents["center"];
          const processedContent = processContent(slide.content);

          return (
            <section key={slide.index} data-transition={transition}>
              <LayoutComponent content={processedContent} image={slide.image} />
            </section>
          );
        })}
      </div>
    </div>
  );
}

export { type SlideData, type SlideLayout };
