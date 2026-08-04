import type { Tag, TagCategory } from "@/lib/models";
import {
  TagBadge as GenericTagBadge,
  type TagBadgeVariant,
} from "@workspace/ui/components/tag-badge";

interface TagBadgeProps {
  tag: Tag | TagCategory;
  className?: string;
  variant?: TagBadgeVariant;
}

export function TagBadge({
  tag,
  className,
  variant = "default",
}: TagBadgeProps) {
  return (
    <GenericTagBadge
      name={tag.name}
      color={tag.color}
      className={className}
      variant={variant}
    />
  );
}
