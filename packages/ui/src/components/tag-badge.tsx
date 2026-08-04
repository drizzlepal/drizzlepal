import { Badge } from "@workspace/ui/components/badge";
import { getColorInlineStyle } from "@workspace/ui/lib/color-utils";

export type TagBadgeVariant =
  | "default"
  | "secondary"
  | "destructive"
  | "outline"
  | "ghost"
  | "link";

interface TagBadgeProps {
  name: string;
  color?: string;
  className?: string;
  variant?: TagBadgeVariant;
}

const DEFAULT_COLOR = "rgba(107, 114, 128, 1)";

export function TagBadge({
  name,
  color,
  className,
  variant = "default",
}: TagBadgeProps) {
  const colorValue = color || DEFAULT_COLOR;
  const colorStyle = getColorInlineStyle(colorValue);

  return (
    <Badge variant={variant} className={className} style={colorStyle} data-testid="tag-badge">
      {name}
    </Badge>
  );
}
