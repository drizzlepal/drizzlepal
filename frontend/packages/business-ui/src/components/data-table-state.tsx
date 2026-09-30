import type { ReactNode } from "react";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { TableCell, TableRow } from "@workspace/ui/components/table";

export function DataTableState({
  loading,
  isEmpty,
  colSpan,
  emptyTitle,
  emptyDescription,
  emptyIcon,
  children,
}: {
  loading: boolean;
  isEmpty: boolean;
  colSpan: number;
  emptyTitle: string;
  emptyDescription: string;
  emptyIcon?: ReactNode;
  children: ReactNode;
}) {
  if (loading)
    return (
      <TableRow>
        <TableCell
          colSpan={colSpan}
          className="text-center text-muted-foreground"
        >
          加载中…
        </TableCell>
      </TableRow>
    );
  if (isEmpty)
    return (
      <TableRow className="h-full">
        <TableCell colSpan={colSpan} className="h-full p-0">
          <EmptyState
            icon={emptyIcon}
            title={emptyTitle}
            description={emptyDescription}
          />
        </TableCell>
      </TableRow>
    );
  return <>{children}</>;
}
