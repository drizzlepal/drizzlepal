import {
  Tooltip,
  TooltipContent,
  TooltipTrigger,
} from "@workspace/ui/components/tooltip";
import { Badge } from "@workspace/ui/components/badge";
import { TagBadge, type TagBadgeVariant } from "@workspace/ui/components/tag-badge";
import { cn } from "@workspace/ui/lib/utils";

interface TagItem {
  name: string;
  color?: string;
}

interface TableTagColumnProps {
  items: TagItem[];
  maxDisplay?: number;
  className?: string;
  variant?: TagBadgeVariant;
}

export function TableTagColumn({
  items,
  maxDisplay = -1,
  className,
  variant = "outline",
}: TableTagColumnProps) {
  const displayItems = maxDisplay > 0 ? items.slice(0, maxDisplay) : items;
  const remainingCount = maxDisplay > 0 ? items.length - maxDisplay : 0;

  if (items.length === 0) {
    return <span className="text-muted-foreground text-sm">-</span>;
  }

  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <div className={cn("flex flex-wrap gap-1 max-w-50", className)}>
          {displayItems.map((item, index) => (
            <TagBadge key={index} name={item.name} color={item.color} variant={variant} />
          ))}
          {remainingCount > 0 && (
            <Badge variant={variant}>+{remainingCount}</Badge>
          )}
        </div>
      </TooltipTrigger>
      <TooltipContent side="top" align="start">
        <div className="flex flex-wrap gap-1">
          {items.map((item, index) => (
            <span key={index}>{item.name}</span>
          ))}
        </div>
      </TooltipContent>
    </Tooltip>
  );
}
