"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";

function Label({
  className,
  htmlFor,
  ...props
}: React.LabelHTMLAttributes<HTMLLabelElement> & { htmlFor?: string }) {
  return (
    <label
      htmlFor={htmlFor}
      className={cn("ui-label text-dp-sm font-medium select-none", className)}
      {...props}
    />
  );
}

export { Label };