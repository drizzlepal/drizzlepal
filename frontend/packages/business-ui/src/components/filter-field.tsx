"use client";

import * as React from "react";

import { cn } from "@workspace/ui/lib/utils";

const DataTableFilterContext = React.createContext<{
  labelWidth?: string;
}>({});

export function useDataTableFilterContext() {
  return React.useContext(DataTableFilterContext);
}

export interface FilterFieldProps extends React.HTMLAttributes<HTMLDivElement> {
  children: React.ReactNode;
  className?: string;
  contentClassName?: string;
}

export function FilterField({
  children,
  className,
  contentClassName,
  ...props
}: FilterFieldProps) {
  return (
    <div
      className={cn("flex items-center gap-2 w-full", className)}
      {...props}
    >
      <div className={cn(contentClassName)}>
        {children}
      </div>
    </div>
  );
}

export { DataTableFilterContext };
