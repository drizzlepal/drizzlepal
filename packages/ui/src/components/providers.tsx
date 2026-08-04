"use client"

import * as React from "react"
import { ThemeProvider as NextThemesProvider } from "next-themes"
import { TooltipProvider } from "@workspace/ui/components/tooltip"

interface ProvidersProps {
  children: React.ReactNode;
  enableTooltip?: boolean;
  themeProps?: Partial<React.ComponentProps<typeof NextThemesProvider>>;
}

export function Providers({
  children,
  enableTooltip = true,
  themeProps,
}: ProvidersProps) {
  const content = (
    <NextThemesProvider
      attribute="class"
      defaultTheme="dark"
      enableSystem
      disableTransitionOnChange
      enableColorScheme
      {...themeProps}
    >
      {children}
    </NextThemesProvider>
  );

  if (enableTooltip) {
    return <TooltipProvider>{content}</TooltipProvider>;
  }

  return content;
}
