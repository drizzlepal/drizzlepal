"use client"

import * as React from "react"
import { Accordion as AccordionPrimitive } from "radix-ui"

import { cn } from "@workspace/ui/lib/utils"
import { animateIfAllowed, stopAnimation } from "@workspace/ui/lib/motion"
import { ChevronDownIcon, ChevronUpIcon } from "lucide-react"

function Accordion({
  className,
  ...props
}: React.ComponentProps<typeof AccordionPrimitive.Root>) {
  return (
    <AccordionPrimitive.Root
      data-slot="accordion"
      className={cn("flex w-full flex-col gap-2", className)}
      {...props}
    />
  )
}

function AccordionItem({
  className,
  ...props
}: React.ComponentProps<typeof AccordionPrimitive.Item>) {
  return (
      <AccordionPrimitive.Item
        data-slot="accordion-item"
        className={cn("overflow-hidden rounded-[var(--neu-radius-lg)] border border-white/70 bg-white/62 shadow-[0_0.875rem_2rem_rgba(15,23,42,0.06)] backdrop-blur-xl dark:border-white/10 dark:bg-white/6 dark:shadow-[0_1.125rem_2.25rem_rgba(0,0,0,0.3)]", className)}
        {...props}
      />
  )
}

function AccordionTrigger({
  className,
  children,
  ...props
}: React.ComponentProps<typeof AccordionPrimitive.Trigger>) {
  const triggerRef = React.useRef<HTMLButtonElement>(null)

  return (
    <AccordionPrimitive.Header className="flex">
      <AccordionPrimitive.Trigger
        ref={triggerRef}
        data-slot="accordion-trigger"
        className={cn(
          "group/accordion-trigger relative flex flex-1 cursor-pointer items-start justify-between rounded-[var(--neu-radius-md)] border border-transparent px-4 py-3.5 text-left text-sm font-semibold tracking-[-0.01em] transition-all duration-150 outline-none hover:-translate-y-[0.0625rem] hover:bg-white/38 active:translate-y-0 active:scale-[0.995] focus-visible:border-ring/40 focus-visible:ring-4 focus-visible:ring-ring/30 disabled:pointer-events-none disabled:opacity-50 **:data-[slot=accordion-trigger-icon]:ml-auto **:data-[slot=accordion-trigger-icon]:size-4 **:data-[slot=accordion-trigger-icon]:text-muted-foreground dark:hover:bg-white/6",
          className
        )}
        {...props}
        onClick={(event) => {
          animateIfAllowed(triggerRef.current, {
            scale: [1, 0.98, 1.01, 1],
            duration: 260,
            ease: "out(3)",
          })
          props.onClick?.(event)
        }}
      >
        {children}
        <ChevronDownIcon data-slot="accordion-trigger-icon" className="pointer-events-none shrink-0 group-aria-expanded/accordion-trigger:hidden" />
        <ChevronUpIcon data-slot="accordion-trigger-icon" className="pointer-events-none hidden shrink-0 group-aria-expanded/accordion-trigger:inline" />
      </AccordionPrimitive.Trigger>
    </AccordionPrimitive.Header>
  )
}

function AccordionContent({
  className,
  children,
  ...props
}: React.ComponentProps<typeof AccordionPrimitive.Content>) {
  const contentRef = React.useRef<HTMLDivElement>(null)

  React.useEffect(() => {
    const node = contentRef.current
    if (!node || node.getAttribute("data-state") !== "open") return

    const animation = animateIfAllowed(node, {
      opacity: [0, 1],
      translateY: [-8, 0],
      duration: 260,
      ease: "out(3)",
    })

    return () => stopAnimation(animation)
  })

  return (
    <AccordionPrimitive.Content
      ref={contentRef}
      data-slot="accordion-content"
      className="overflow-hidden text-sm data-open:animate-accordion-down data-closed:animate-accordion-up"
      {...props}
    >
      <div
        className={cn(
          "h-(--radix-accordion-content-height) px-4 pt-0 pb-4 text-muted-foreground [&_a]:underline [&_a]:underline-offset-3 [&_a]:hover:text-foreground [&_p:not(:last-child)]:mb-4",
          className
        )}
      >
        {children}
      </div>
    </AccordionPrimitive.Content>
  )
}

export { Accordion, AccordionItem, AccordionTrigger, AccordionContent }
