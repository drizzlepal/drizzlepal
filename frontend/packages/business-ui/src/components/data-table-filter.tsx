"use client";

import * as React from "react";

import { cn } from "@workspace/ui/lib/utils";

const DataTableFilterContext = React.createContext<{
  labelWidth?: string;
  labelAlign?: "left" | "right";
}>({});

export interface DataTableFilterFieldProps {
  label: string;
  labelWidth?: string;
  labelAlign?: "left" | "right";
  children: React.ReactNode;
}

export function DataTableFilterField({
  label,
  labelWidth,
  labelAlign: propLabelAlign,
  children,
}: DataTableFilterFieldProps) {
  const { labelWidth: contextLabelWidth, labelAlign: contextLabelAlign } =
    React.useContext(DataTableFilterContext);
  const effectiveLabelWidth = labelWidth ?? contextLabelWidth ?? "w-20";
  const effectiveLabelAlign = propLabelAlign ?? contextLabelAlign ?? "right";

  return (
    <div className="flex items-center gap-2">
      <span
        className={cn(
          "text-sm font-medium text-foreground shrink-0",
          effectiveLabelWidth,
          effectiveLabelAlign === "right" ? "text-right" : "text-left",
        )}
      >
        {label}
      </span>
      {children}
    </div>
  );
}

export interface DataTableFilterRowProps extends React.HTMLAttributes<HTMLDivElement> {
  children: React.ReactNode;
  labelWidth?: string;
  labelAlign?: "left" | "right";
}

export function DataTableFilterRow({
  children,
  labelWidth,
  labelAlign,
  className,
  ...props
}: DataTableFilterRowProps) {
  return (
    <DataTableFilterContext.Provider value={{ labelWidth, labelAlign }}>
      <div
        className={cn("flex flex-wrap items-center gap-3", className)}
        {...props}
      >
        {children}
      </div>
    </DataTableFilterContext.Provider>
  );
}

export interface DataTableFilterProps extends React.HTMLAttributes<HTMLDivElement> {
  children: React.ReactNode;
  labelWidth?: string;
  labelAlign?: "left" | "right";
}

export function DataTableFilter({
  children,
  labelWidth,
  labelAlign,
  className,
  ...props
}: DataTableFilterProps) {
  return (
    <DataTableFilterContext.Provider value={{ labelWidth, labelAlign }}>
      <div className={cn("flex flex-col gap-3 w-full", className)} {...props}>
        {children}
      </div>
    </DataTableFilterContext.Provider>
  );
}
