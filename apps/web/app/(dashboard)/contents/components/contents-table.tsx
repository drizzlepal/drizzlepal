import { Inbox, Pencil, Trash2 } from "lucide-react";
import { Eye } from "lucide-react";
import { TagGroup } from "@workspace/business-ui/components/tag-group";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import type { Content } from "@workspace/domains-content/domain";
import { ContentBodyFormatBadge as BodyFormatBadge, ContentStatusBadge as StatusBadge, ContentTypeBadge as TypeBadge, ContentVisibilityBadge as VisibilityBadge } from "@workspace/business-ui/components/content-badges";
import { HighlightText } from "./content-highlight";
import { formatDateTime, parseDateTime } from "@workspace/commons/utils/date";

interface ContentsTableProps {
  records: Content[];
  loading: boolean;
  onView: (content: Content) => void;
  onEdit: (content: Content) => void;
  onDelete: (content: Content) => void;
}

export function ContentsTable({
  records,
  loading,
  onView,
  onEdit,
  onDelete,
}: ContentsTableProps) {
  return (
    <Table
      containerClassName="h-full"
      className={records.length === 0 ? "h-full" : undefined}
    >
      <TableHeader>
          <TableRow>
            <TableHead>标题</TableHead>
            <TableHead>类型</TableHead>
            <TableHead>正文格式</TableHead>
            <TableHead>状态</TableHead>
            <TableHead>可见性</TableHead>
            <TableHead>标签</TableHead>
            <TableHead>更新时间</TableHead>
            <TableHead className="text-center" fixedRight>操作</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <DataTableState
          loading={loading}
          isEmpty={records.length === 0}
          colSpan={8}
          emptyTitle="暂无内容"
          emptyDescription="当前筛选下没有可展示的内容，试试调整条件或新建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((content) => (
            <TableRow key={content.id}>
              <TableCell>
                <div className="flex min-w-0 max-w-80 flex-col gap-0.5">
                  <HighlightText
                    value={content.highlight?.title || content.title}
                    className="truncate font-medium [&_em]:rounded-[0.25rem] [&_em]:bg-amber-500/18 [&_em]:px-1 [&_em]:font-semibold [&_em]:not-italic [&_mark]:rounded-[0.25rem] [&_mark]:bg-amber-500/18 [&_mark]:px-1"
                  />
                  {content.summary || content.highlight?.summary ? (
                    <HighlightText
                      value={content.highlight?.summary || content.summary}
                      className="truncate text-xs text-muted-foreground [&_em]:rounded-[0.25rem] [&_em]:bg-amber-500/18 [&_em]:px-1 [&_em]:font-medium [&_em]:not-italic [&_mark]:rounded-[0.25rem] [&_mark]:bg-amber-500/18 [&_mark]:px-1"
                    />
                  ) : null}
                  {content.highlight?.body ? (
                    <HighlightText
                      value={content.highlight.body}
                      className="truncate text-[0.6875rem] text-muted-foreground/85 [&_em]:rounded-[0.25rem] [&_em]:bg-amber-500/18 [&_em]:px-1 [&_em]:font-medium [&_em]:not-italic [&_mark]:rounded-[0.25rem] [&_mark]:bg-amber-500/18 [&_mark]:px-1"
                    />
                  ) : null}
                </div>
              </TableCell>
              <TableCell>
                <TypeBadge type={content.type} />
              </TableCell>
              <TableCell>
                <div className="flex flex-col gap-1">
                  <BodyFormatBadge bodyFormat={content.bodyFormat || "PLAIN_TEXT"} />
                  {content.attachments && content.attachments.length > 0 ? (
                    <span className="text-[0.6875rem] text-muted-foreground">
                      {content.attachments.length} 个附件
                    </span>
                  ) : null}
                </div>
              </TableCell>
              <TableCell>
                <StatusBadge status={content.status} />
              </TableCell>
              <TableCell>
                <VisibilityBadge visibility={content.visibility} />
              </TableCell>
              <TableCell>
                {content.tags && content.tags.length > 0 ? (
                  <TagGroup tags={content.tags} className="max-w-48" />
                ) : (
                  <span className="text-muted-foreground">-</span>
                )}
              </TableCell>
              <TableCell>
                <span className="whitespace-nowrap text-sm text-muted-foreground">
                  {formatDateTime(parseDateTime(content.updatedAt))}
                </span>
              </TableCell>
              <TableCell fixedRight>
                <div className="flex items-center justify-center gap-1">
                  <TableRowAction
                    icon={<Eye />}
                    label="详情"
                    tooltip="详情"
                    onClick={() => onView(content)}
                  />
                  <TableRowAction
                    icon={<Pencil />}
                    label="编辑"
                    tooltip="编辑"
                    onClick={() => onEdit(content)}
                  />
                  <TableRowAction
                    icon={<Trash2 />}
                    label="删除"
                    tooltip="删除"
                    className="text-destructive hover:text-destructive"
                    onClick={() => onDelete(content)}
                  />
                </div>
              </TableCell>
            </TableRow>
          ))}
        </DataTableState>
      </TableBody>
    </Table>
  );
}
