"use client"

import * as React from "react"
import { createContext, useContext, useEffect, useRef, useState } from "react"

import { cn } from "@workspace/ui/lib/utils"

const TableContext = createContext<boolean>(true)

function Table({
  className,
  containerClassName,
  ...props
}: React.ComponentProps<"table"> & { containerClassName?: string }) {
  const containerRef = useRef<HTMLDivElement>(null)
  const [hasVScroll, setHasVScroll] = useState(false)

  useEffect(() => {
    const el = containerRef.current
    if (!el) return
    const update = () => {
      const node = containerRef.current
      if (!node) return
      setHasVScroll(node.scrollHeight > node.clientHeight + 1)
    }
    update()
    const observer = new ResizeObserver(update)
    observer.observe(el)
    if (el.firstElementChild) observer.observe(el.firstElementChild)
    return () => observer.disconnect()
  }, [])

  return (
    <TableContext.Provider value={hasVScroll}>
      <div
        ref={containerRef}
        data-slot="table-container"
        className={cn(
          "relative h-full w-full overflow-x-auto overflow-y-auto rounded-md rounded-b-md border border-white/70 bg-white/62 p-0 shadow-[0_1.125rem_2.625rem_rgba(15,23,42,0.08)] backdrop-blur-2xl dark:border-white/10 dark:bg-white/5 dark:shadow-[0_1.375rem_3rem_rgba(0,0,0,0.32)]",
          containerClassName,
        )}
      >
        <table
          data-slot="table"
          className={cn("w-full caption-bottom rounded-b-md text-sm", className)}
          {...props}
        />
      </div>
    </TableContext.Provider>
  )
}

function TableHeader({ className, ...props }: React.ComponentProps<"thead">) {
  const hasVScroll = useContext(TableContext)
  return (
    <thead
      data-slot="table-header"
      className={cn(
        "sticky top-0 z-20 bg-white [&_tr]:border-b [&_tr]:border-white/45 [&_tr:hover]:bg-transparent dark:bg-[#17171b] dark:[&_tr]:border-white/8 dark:[&_tr:hover]:bg-transparent",
        hasVScroll &&
        "shadow-[0_0.75rem_1rem_-0.375rem_rgba(15,23,42,0.16)] dark:shadow-[0_0.75rem_1rem_-0.375rem_rgba(0,0,0,0.55)]",
        className,
      )}
      {...props}
    />
  )
}

function TableBody({ className, ...props }: React.ComponentProps<"tbody">) {
  return (
    <tbody
      data-slot="table-body"
      className={cn("[&_tr:last-child]:border-0", className)}
      {...props}
    />
  )
}

function TableFooter({ className, ...props }: React.ComponentProps<"tfoot">) {
  return (
    <tfoot
      data-slot="table-footer"
      className={cn("border-t border-white/50 bg-white/34 font-medium backdrop-blur-xl [&>tr]:last:border-b-0 dark:border-white/8 dark:bg-white/4", className)}
      {...props}
    />
  )
}

function TableRow({ className, ...props }: React.ComponentProps<"tr">) {
  return (
    <tr
      data-slot="table-row"
      className={cn("group border-b border-white/45 transition-colors hover:bg-white/42 data-[state=selected]:bg-white/58 dark:border-white/8 dark:hover:bg-white/6 dark:data-[state=selected]:bg-white/10", className)}
      {...props}
    />
  )
}

function TableHead({
  className,
  fixedLeft,
  fixedRight,
  ...props
}: React.ComponentProps<"th"> & {
  fixedLeft?: boolean;
  fixedRight?: boolean;
}) {
  return (
    <th
      data-slot="table-head"
      className={cn(
        "h-(--control-h-lg) px-4 text-left align-middle text-[0.75rem] font-semibold uppercase tracking-[0.08em] whitespace-nowrap text-muted-foreground [&:has([role=checkbox])]:pr-0",
        fixedLeft &&
        "sticky left-0 z-30 bg-white shadow-[inset_0.0625rem_0_0_rgba(148,163,184,0.6),0.75rem_0_1rem_-0.375rem_rgba(15,23,42,0.16)] dark:bg-[#17171b] dark:shadow-[inset_0.0625rem_0_0_rgba(255,255,255,0.18),0.75rem_0_1rem_-0.375rem_rgba(0,0,0,0.55)]",
        fixedRight &&
        "sticky right-0 z-30 bg-white shadow-[inset_-0.0625rem_0_0_rgba(148,163,184,0.6),-0.75rem_0_1rem_-0.375rem_rgba(15,23,42,0.16)] dark:bg-[#17171b] dark:shadow-[inset_-0.0625rem_0_0_rgba(255,255,255,0.18),-0.75rem_0_1rem_-0.375rem_rgba(0,0,0,0.55)]",
        className,
      )}
      {...props}
    />
  )
}

function TableCell({
  className,
  fixedLeft,
  fixedRight,
  ...props
}: React.ComponentProps<"td"> & {
  fixedLeft?: boolean;
  fixedRight?: boolean;
}) {
  return (
    <td
      data-slot="table-cell"
      className={cn(
        "px-4 py-3 align-middle whitespace-nowrap [&:has([role=checkbox])]:pr-0",
        fixedLeft &&
        "sticky left-0 z-10 bg-white shadow-[inset_0.0625rem_0_0_rgba(148,163,184,0.6),0.75rem_0_1rem_-0.375rem_rgba(15,23,42,0.16)] dark:bg-[#17171b] dark:shadow-[inset_0.0625rem_0_0_rgba(255,255,255,0.18),0.75rem_0_1rem_-0.375rem_rgba(0,0,0,0.55)]",
        fixedRight &&
        "sticky right-0 z-10 bg-white shadow-[inset_-0.0625rem_0_0_rgba(148,163,184,0.6),-0.75rem_0_1rem_-0.375rem_rgba(15,23,42,0.16)] dark:bg-[#17171b] dark:shadow-[inset_-0.0625rem_0_0_rgba(255,255,255,0.18),-0.75rem_0_1rem_-0.375rem_rgba(0,0,0,0.55)]",
        className,
      )}
      {...props}
    />
  )
}

function TableCaption({
  className,
  ...props
}: React.ComponentProps<"caption">) {
  return (
    <caption
      data-slot="table-caption"
      className={cn("text-muted-foreground mt-4 text-sm", className)}
      {...props}
    />
  )
}

export {
  Table,
  TableHeader,
  TableBody,
  TableFooter,
  TableHead,
  TableRow,
  TableCell,
  TableCaption,
}
