import type { Tag, TagCategory } from "@/lib/models";
import type { TagBadgeVariant } from "@workspace/ui/components/tag-badge";
import {
  TableTagColumn as GenericTableTagColumn,
} from "@workspace/ui/components/table-tag-column";

interface TableTagColumnProps {
  tags: (Tag | TagCategory)[];
  maxDisplay?: number;
  className?: string;
  variant?: TagBadgeVariant;
}

export function TableTagColumn({
  tags,
  maxDisplay = -1,
  className,
  variant = "outline",
}: TableTagColumnProps) {
  return (
    <GenericTableTagColumn
      items={tags}
      maxDisplay={maxDisplay}
      className={className}
      variant={variant}
    />
  );
}
