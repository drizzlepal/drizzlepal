import { Badge } from "@workspace/ui/components/badge";
import {
  Tooltip,
  TooltipContent,
  TooltipTrigger,
} from "@workspace/ui/components/tooltip";
import { cn } from "@workspace/ui/lib/utils";

import { Tag } from "./tag";

export interface TagGroupItem {
  name: string;
  color?: string | null;
  description?: string | null;
}

interface TagGroupProps {
  tags: TagGroupItem[];
  max?: number;
  className?: string;
  onOverflowClick?: () => void;
}

export function TagGroup({
  tags,
  max,
  className,
  onOverflowClick,
}: TagGroupProps) {
  const limit =
    typeof max === "number" ? Math.max(0, Math.floor(max)) : Infinity;
  const visible = tags.slice(0, limit);
  const hiddenCount = tags.length - visible.length;

  return (
    <div className={cn("flex flex-wrap items-center gap-1.5", className)}>
      {visible.map((tag, index) => (
        <Tag
          key={`${tag.name}-${tag.color ?? ""}-${index}`}
          name={tag.name}
          color={tag.color}
          description={tag.description}
        />
      ))}
      {hiddenCount > 0 &&
        (onOverflowClick ? (
          <Badge
            className="cursor-pointer select-none"
            onClick={onOverflowClick}
          >
            +{hiddenCount}
          </Badge>
        ) : (
          <Tooltip>
            <TooltipTrigger asChild>
              <Badge className="cursor-pointer select-none">
                +{hiddenCount}
              </Badge>
            </TooltipTrigger>
            <TooltipContent className="max-w-72 rounded-(--neu-radius-md)">
              <div className="flex flex-wrap items-center gap-1.5">
                {tags.map((tag, index) => (
                  <Tag
                    key={`${tag.name}-${tag.color ?? ""}-${index}`}
                    name={tag.name}
                    color={tag.color}
                  />
                ))}
              </div>
            </TooltipContent>
          </Tooltip>
        ))}
    </div>
  );
}
