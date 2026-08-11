import { EmptyState } from "@workspace/ui/components/empty-state";
import {
  TableCell,
  TableRow,
} from "@workspace/ui/components/table";

interface DataTableStateProps {
  loading: boolean;
  isEmpty: boolean;
  colSpan: number;
  emptyTitle: string;
  emptyDescription: string;
  emptyIcon?: React.ReactNode;
  children: React.ReactNode;
}

export function DataTableState({
  loading,
  isEmpty,
  colSpan,
  emptyTitle,
  emptyDescription,
  emptyIcon,
  children,
}: DataTableStateProps) {
  if (loading) {
    return (
      <TableRow>
        <TableCell colSpan={colSpan} className="text-center text-muted-foreground">
          加载中…
        </TableCell>
      </TableRow>
    );
  }

  if (isEmpty) {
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
  }

  return <>{children}</>;
}
