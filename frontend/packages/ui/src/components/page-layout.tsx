import * as React from "react"
import { cva, type VariantProps } from "class-variance-authority"

import { cn } from "@workspace/ui/lib/utils"

const pageLayoutVariants = cva("w-full min-h-screen flex flex-col")

const pageLayoutSectionVariants = cva("min-w-0", {
  variants: {
    section: {
      top: "shrink-0 min-h-[var(--tel-layout-header-height)]",
      middle:
        "flex-1 w-[100vw] min-h-[calc(100vh-var(--tel-layout-header-height)-var(--tel-layout-footer-height))]",
      bottom: "shrink-0 min-h-[var(--tel-layout-footer-height)]",
    },
    inset: {
      true: "px-5 py-4",
      false: "",
    },
  },
})

type PageLayoutProps = React.ComponentProps<"div">

interface PageLayoutSectionProps
  extends React.ComponentProps<"div">,
    VariantProps<typeof pageLayoutSectionVariants> {
  section: "top" | "middle" | "bottom"
}

function PageLayout({ className, ...props }: PageLayoutProps) {
  return <div data-slot="page-layout" className={cn(pageLayoutVariants(), className)} {...props} />
}

function PageLayoutSection({ className, inset, section, ...props }: PageLayoutSectionProps) {
  return (
    <div
      data-slot={`page-layout-${section}`}
      className={cn(pageLayoutSectionVariants({ section, inset }), className)}
      {...props}
    />
  )
}

function PageLayoutHeader(props: Omit<PageLayoutSectionProps, "section">) {
  return <PageLayoutSection section="top" {...props} />
}

function PageLayoutBody(props: Omit<PageLayoutSectionProps, "section">) {
  return <PageLayoutSection section="middle" {...props} />
}

function PageLayoutFooter(props: Omit<PageLayoutSectionProps, "section">) {
  return <PageLayoutSection section="bottom" {...props} />
}

export { PageLayout, PageLayoutHeader, PageLayoutBody, PageLayoutFooter, pageLayoutVariants, pageLayoutSectionVariants }
