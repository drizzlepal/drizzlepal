import { Badge } from "@workspace/ui/components/badge";
import type {
  ContentBodyFormat,
  ContentStatus,
  ContentType,
  ContentVisibility,
} from "@workspace/domains-content/domain";
import {
  CONTENT_BODY_FORMAT_LABELS,
  CONTENT_STATUS_LABELS,
  CONTENT_TYPE_LABELS,
  CONTENT_VISIBILITY_LABELS,
} from "@workspace/domains-content/domain";

export function ContentTypeBadge({ type }: { type: ContentType }) {
  return <Badge variant="outline">{CONTENT_TYPE_LABELS[type]}</Badge>;
}
export function ContentStatusBadge({ status }: { status: ContentStatus }) {
  return (
    <Badge
      variant={
        status === "PUBLISHED"
          ? "default"
          : status === "ARCHIVED"
            ? "destructive"
            : "secondary"
      }
    >
      {CONTENT_STATUS_LABELS[status]}
    </Badge>
  );
}
export function ContentVisibilityBadge({
  visibility,
}: {
  visibility: ContentVisibility;
}) {
  return (
    <Badge variant={visibility === "PUBLIC" ? "default" : "secondary"}>
      {CONTENT_VISIBILITY_LABELS[visibility]}
    </Badge>
  );
}
export function ContentBodyFormatBadge({
  bodyFormat,
}: {
  bodyFormat?: string | null;
}) {
  // 无正文类型（如多媒体）没有正文格式，不渲染徽章而不是假托纯文本
  if (!bodyFormat) return null;
  return (
    <Badge variant="outline">
      {CONTENT_BODY_FORMAT_LABELS[bodyFormat as ContentBodyFormat] ??
        bodyFormat}
    </Badge>
  );
}

export const TypeBadge = ContentTypeBadge;
export const StatusBadge = ContentStatusBadge;
export const VisibilityBadge = ContentVisibilityBadge;
export const BodyFormatBadge = ContentBodyFormatBadge;
