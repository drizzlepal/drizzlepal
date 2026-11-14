import * as React from "react"
import { cva, type VariantProps } from "class-variance-authority"

import { cn } from "@workspace/ui/lib/utils"

const pageLayoutVariants = cva("flex min-h-screen flex-col")

const pageLayoutSectionVariants = cva("min-w-0", {
  variants: {
    section: {
      top: "shrink-0",
      middle: "flex-1",
      bottom: "shrink-0",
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

function PageLayoutSection({ className, inset, section, ...props }: PageLayoutSectionProps) {
  return (
    <div
      data-slot={`page-layout-${section}`}
      className={cn(pageLayoutSectionVariants({ section, inset }), className)}
      {...props}
    />
  )
}

function PageLayout({ className, children, ...props }: PageLayoutProps) {
  return (
    <div data-slot="page-layout" className={cn(pageLayoutVariants(), className)} {...props}>
      {children}
    </div>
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
