"use client"

import * as React from "react"
import { ThemeProvider } from "@workspace/ui/components/theme-provider"
import { TooltipProvider } from "@workspace/ui/components/tooltip"

interface ProvidersProps {
  children: React.ReactNode;
  enableTooltip?: boolean;
  themeProps?: Partial<React.ComponentProps<typeof ThemeProvider>>;
}

export function Providers({
  children,
  enableTooltip = true,
  themeProps,
}: ProvidersProps) {
  const content = (
    <ThemeProvider
      defaultTheme="system"
      enableSystem
      disableTransitionOnChange
      enableColorScheme
      {...themeProps}
    >
      {children}
    </ThemeProvider>
  );

  if (enableTooltip) {
    return <TooltipProvider>{content}</TooltipProvider>;
  }

  return content;
}
