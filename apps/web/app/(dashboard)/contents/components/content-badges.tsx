import { Badge } from "@workspace/ui/components/badge";
import { cn } from "@workspace/ui/lib/utils";
import { CONTENT_BODY_FORMAT_LABELS, CONTENT_STATUS_LABELS, CONTENT_TYPE_LABELS, CONTENT_VISIBILITY_LABELS } from "@workspace/domains-content/domain";
import type { ContentStatus, ContentType, ContentVisibility } from "@workspace/domains-content/domain";

const TYPE_STYLES: Record<ContentType, string> = {
  NOTE: "border-gray-500/35 bg-gray-500/12 text-gray-600 dark:border-gray-400/35 dark:bg-gray-400/12 dark:text-gray-400",
  ARTICLE:
    "border-primary/35 bg-primary/12 text-primary",
  DOCUMENT:
    "border-sky-600/35 bg-sky-600/12 text-sky-700 dark:border-sky-400/35 dark:bg-sky-400/12 dark:text-sky-400",
  MULTIMEDIA:
    "border-fuchsia-600/35 bg-fuchsia-600/12 text-fuchsia-700 dark:border-fuchsia-400/35 dark:bg-fuchsia-400/12 dark:text-fuchsia-400",
};

const STATUS_STYLES: Record<ContentStatus, string> = {
  DRAFT: "border-gray-500/35 bg-gray-500/12 text-gray-600 dark:border-gray-400/35 dark:bg-gray-400/12 dark:text-gray-400",
  PUBLISHED:
    "border-emerald-600/35 bg-emerald-600/12 text-emerald-700 dark:border-emerald-400/35 dark:bg-emerald-400/12 dark:text-emerald-400",
  ARCHIVED: "border-destructive/35 bg-destructive/12 text-destructive",
};

const VISIBILITY_STYLES: Record<ContentVisibility, string> = {
  PRIVATE: "border-gray-500/35 bg-gray-500/12 text-gray-600 dark:border-gray-400/35 dark:bg-gray-400/12 dark:text-gray-400",
  PUBLIC: "border-amber-600/35 bg-amber-600/12 text-amber-700 dark:border-amber-400/35 dark:bg-amber-400/12 dark:text-amber-400",
};

const BODY_FORMAT_STYLES: Record<string, string> = {
  MARKDOWN: "border-violet-600/35 bg-violet-600/12 text-violet-700 dark:border-violet-400/35 dark:bg-violet-400/12 dark:text-violet-400",
  HTML: "border-sky-600/35 bg-sky-600/12 text-sky-700 dark:border-sky-400/35 dark:bg-sky-400/12 dark:text-sky-400",
  PLAIN_TEXT: "border-stone-500/35 bg-stone-500/12 text-stone-700 dark:border-stone-400/35 dark:bg-stone-400/12 dark:text-stone-300",
};

export function TypeBadge({ type }: { type: ContentType }) {
  return (
    <Badge className={cn(TYPE_STYLES[type])}>
      {CONTENT_TYPE_LABELS[type]}
    </Badge>
  );
}

export function StatusBadge({ status }: { status: ContentStatus }) {
  return (
    <Badge className={cn(STATUS_STYLES[status])}>
      {CONTENT_STATUS_LABELS[status]}
    </Badge>
  );
}

export function VisibilityBadge({ visibility }: { visibility: ContentVisibility }) {
  return (
    <Badge className={cn(VISIBILITY_STYLES[visibility])}>
      {CONTENT_VISIBILITY_LABELS[visibility]}
    </Badge>
  );
}

export function BodyFormatBadge({ bodyFormat }: { bodyFormat: string }) {
  return (
    <Badge className={cn(BODY_FORMAT_STYLES[bodyFormat] ?? BODY_FORMAT_STYLES.PLAIN_TEXT)}>
      {CONTENT_BODY_FORMAT_LABELS[bodyFormat] ?? bodyFormat}
    </Badge>
  );
}
