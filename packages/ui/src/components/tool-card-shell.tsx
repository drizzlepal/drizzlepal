import * as React from "react";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@workspace/ui/components/card";

interface ToolCardShellProps {
  title: string;
  children: React.ReactNode;
  className?: string;
}

export function ToolCardShell({ title, children, className }: ToolCardShellProps) {
  return (
    <Card className={className} data-testid="tool-card-shell">
      <CardHeader>
        <CardTitle>{title}</CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        {children}
      </CardContent>
    </Card>
  );
}
