declare module "reveal.js" {
  interface RevealOptions {
    hash?: boolean;
    slideNumber?: boolean | "c" | "c/t" | "h/v" | "h.v";
    progress?: boolean;
    center?: boolean;
    transition?: "none" | "fade" | "slide" | "concave" | "zoom" | "convex";
    theme?: string;
    plugins?: unknown[];
    markdown?: {
      gfm?: boolean;
      breaks?: boolean;
    };
  }

  interface Reveal {
    initialize(options?: RevealOptions): Promise<void>;
    destroy(): void;
    sync(): void;
    layout(): void;
    getIndices(): { h: number; v: number };
    getSlidePastCount(): number;
    getTotalSlides(): number;
    next(): boolean;
    prev(): boolean;
    slide(h: number, v?: number, f?: number): boolean;
    on(event: string, listener: () => void): void;
  }

  const Reveal: new (element: HTMLElement, options?: RevealOptions) => Reveal;
  export default Reveal;
}

declare module "reveal.js/plugin/highlight/highlight" {
  const Highlight: unknown;
  export default Highlight;
}

declare module "reveal.js/plugin/markdown/markdown" {
  const Markdown: unknown;
  export default Markdown;
}

declare module "reveal.js/dist/*.css";
