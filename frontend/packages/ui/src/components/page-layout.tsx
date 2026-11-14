"use client";

import * as React from "react";
import { cva, type VariantProps } from "class-variance-authority";

import { cn } from "@workspace/ui/lib/utils";

const pageLayoutVariants = cva("flex min-h-screen flex-col");

const pageLayoutSectionVariants = cva("min-w-0", {
  variants: {
    section: {
      top: "shrink-0",
      middle: "flex flex-1 w-full",
      bottom: "shrink-0",
    },
    inset: {
      true: "px-5 py-4",
      false: "",
    },
  },
});

type PageLayoutProps = React.ComponentProps<"div">;

interface PageLayoutSectionProps
  extends
    React.ComponentProps<"div">,
    VariantProps<typeof pageLayoutSectionVariants> {
  section: "top" | "middle" | "bottom";
}

const PageLayoutSection = React.forwardRef<
  HTMLDivElement,
  PageLayoutSectionProps
>(function PageLayoutSection(
  { className, inset, section, style, ...props },
  ref,
) {
  const sectionStyle: React.CSSProperties = { ...style };
  if (section === "middle") {
    sectionStyle.minHeight =
      style?.minHeight ??
      `calc(100vh - var(--dp-layout-top-h,0px) - var(--dp-layout-bottom-h,0px))`;
  }
  return (
    <div
      ref={ref}
      data-slot={`page-layout-${section}`}
      className={cn(pageLayoutSectionVariants({ section, inset }), className)}
      style={sectionStyle}
      {...props}
    />
  );
});

const PageLayoutHeader = React.forwardRef<
  HTMLDivElement,
  Omit<PageLayoutSectionProps, "section">
>(function PageLayoutHeader(props, ref) {
  return <PageLayoutSection section="top" ref={ref} {...props} />;
});

const PageLayoutBody = React.forwardRef<
  HTMLDivElement,
  Omit<PageLayoutSectionProps, "section">
>(function PageLayoutBody(props, ref) {
  return <PageLayoutSection section="middle" ref={ref} {...props} />;
});

const PageLayoutFooter = React.forwardRef<
  HTMLDivElement,
  Omit<PageLayoutSectionProps, "section">
>(function PageLayoutFooter(props, ref) {
  return <PageLayoutSection section="bottom" ref={ref} {...props} />;
});

function PageLayout({ className, children, ...props }: PageLayoutProps) {
  const layoutRef = React.useRef<HTMLDivElement>(null);

  // 在首次绘制前测量 top/bottom 实际高度，直接写入布局容器的 CSS 变量，
  // 使 middle 的 min-height = 100vh - top - bottom，无闪烁、无重新渲染。
  React.useLayoutEffect(() => {
    const measure = () => {
      if (!layoutRef.current) return;
      const top = layoutRef.current.querySelector<HTMLElement>(
        '[data-slot="page-layout-top"]',
      );
      const bottom = layoutRef.current.querySelector<HTMLElement>(
        '[data-slot="page-layout-bottom"]',
      );
      const topH = top?.getBoundingClientRect().height ?? 0;
      const bottomH = bottom?.getBoundingClientRect().height ?? 0;
      layoutRef.current.style.setProperty("--dp-layout-top-h", `${topH}px`);
      layoutRef.current.style.setProperty(
        "--dp-layout-bottom-h",
        `${bottomH}px`,
      );
    };
    measure();
    window.addEventListener("resize", measure);
    return () => window.removeEventListener("resize", measure);
  }, []);

  return (
    <div
      ref={layoutRef}
      data-slot="page-layout"
      className={cn(pageLayoutVariants(), className)}
      {...props}
    >
      {children}
    </div>
  );
}

export {
  PageLayout,
  PageLayoutHeader,
  PageLayoutBody,
  PageLayoutFooter,
  pageLayoutVariants,
  pageLayoutSectionVariants,
};
