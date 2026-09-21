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
          "ui-table-surface relative h-full w-full overflow-x-auto overflow-y-auto p-0",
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
        "ui-table-header sticky top-0 z-20 [&_tr]:border-b [&_tr]:border-border/70 [&_tr:hover]:bg-transparent",
        hasVScroll &&
        "shadow-(--dp-shadow-control)",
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
      className={cn("border-t border-border/70 bg-(--dp-surface-2) font-medium backdrop-blur-xl [&>tr]:last:border-b-0", className)}
      {...props}
    />
  )
}

function TableRow({ className, ...props }: React.ComponentProps<"tr">) {
  return (
    <tr
      data-slot="table-row"
      className={cn("ui-table-row group border-b transition-colors data-[state=selected]:bg-accent/60", className)}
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
        "h-(--control-h-lg) px-4 text-left align-middle text-dp-xs font-semibold uppercase tracking-[0.08em] whitespace-nowrap text-muted-foreground [&:has([role=checkbox])]:pr-0",
        fixedLeft && "ui-table-sticky-left sticky left-0 z-30",
        fixedRight && "ui-table-sticky-right sticky right-0 z-30",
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
        fixedLeft && "ui-table-cell-sticky-left sticky left-0 z-10",
        fixedRight && "ui-table-cell-sticky-right sticky right-0 z-10",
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
