export function sanitizeHighlightHtml(value: string): string {
  return value
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/&lt;(\/?)(em|mark)&gt;/g, "<$1$2>");
}

export function HighlightText({
  value,
  className,
}: {
  value: string;
  className?: string;
}) {
  return (
    <span
      className={className}
      dangerouslySetInnerHTML={{ __html: sanitizeHighlightHtml(value) }}
    />
  );
}
