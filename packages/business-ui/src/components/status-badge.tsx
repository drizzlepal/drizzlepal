import { Badge } from "@workspace/ui/components/badge";

const LABELS: Record<string, string> = {
  ACTIVE: "启用",
  INACTIVE: "停用",
  LOCKED: "锁定",
  DELETED: "已删除",
};
const VARIANTS: Record<
  string,
  "default" | "secondary" | "destructive" | "outline"
> = {
  ACTIVE: "default",
  INACTIVE: "secondary",
  LOCKED: "destructive",
  DELETED: "outline",
};

export function AuthStatusBadge({ status }: { status?: string | null }) {
  if (!status) return <span className="text-muted-foreground">-</span>;
  return (
    <Badge variant={VARIANTS[status] ?? "secondary"}>
      {LABELS[status] ?? status}
    </Badge>
  );
}
