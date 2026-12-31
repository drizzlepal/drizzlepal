import { Archive, ArchiveRestore, Inbox, Pencil, Send, Trash2, Undo2 } from "lucide-react";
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
import { Permission } from "@/components/permission";
import { HighlightText } from "./content-highlight";
import { formatDateTime, parseDateTime } from "@workspace/commons/utils/date";

export type ContentTransition =
  | "publish"
  | "unpublish"
  | "archive"
  | "unarchive";

interface ContentsTableProps {
  records: Content[];
  loading: boolean;
  onView: (content: Content) => void;
  onEdit: (content: Content) => void;
  onDelete: (content: Content) => void;
  onTransition?: (content: Content, action: ContentTransition) => void;
}

export function ContentsTable({
  records,
  loading,
  onView,
  onEdit,
  onDelete,
  onTransition,
}: ContentsTableProps) {
  const renderTransitionActions = (content: Content) => {
    if (!onTransition) return null;
    if (content.status === "DRAFT") {
      return (
        <Permission resource="api.contents.publish">
          <TableRowAction
            icon={<Send />}
            label="发布"
            tooltip="发布"
            onClick={() => onTransition(content, "publish")}
          />
        </Permission>
      );
    }
    if (content.status === "PUBLISHED") {
      return (
        <>
          <Permission resource="api.contents.publish">
            <TableRowAction
              icon={<Undo2 />}
              label="取消发布"
              tooltip="取消发布"
              onClick={() => onTransition(content, "unpublish")}
            />
          </Permission>
          <Permission resource="api.contents.archive">
            <TableRowAction
              icon={<Archive />}
              label="归档"
              tooltip="归档"
              onClick={() => onTransition(content, "archive")}
            />
          </Permission>
        </>
      );
    }
    return (
      <Permission resource="api.contents.archive">
        <TableRowAction
          icon={<ArchiveRestore />}
          label="恢复"
          tooltip="恢复"
          onClick={() => onTransition(content, "unarchive")}
        />
      </Permission>
    );
  };
  return (
    <Table
      containerClassName="h-full"
      className={records.length === 0 ? "h-full" : undefined}
    >
      <TableHeader>
          <TableRow>
            <TableHead className="w-12 text-center">序号</TableHead>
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
          colSpan={9}
          emptyTitle="暂无内容"
          emptyDescription="当前筛选下没有可展示的内容，试试调整条件或新建。"
          emptyIcon={<Inbox className="text-muted-foreground" />}
        >
          {records.map((content, index) => (
            <TableRow
              key={content.id}
              onDoubleClick={(event) => {
                if ((event.target as HTMLElement).closest("button, a")) return;
                window.open(
                  `/article/${content.id}`,
                  "_blank",
                  "noopener,noreferrer",
                );
              }}
            >
              <TableCell className="text-center text-sm tabular-nums text-muted-foreground">
                {index + 1}
              </TableCell>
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
                  <BodyFormatBadge bodyFormat={content.bodyFormat} />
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
              <TableCell
                fixedRight
                onDoubleClick={(event) => event.stopPropagation()}
              >
                <div className="flex items-center justify-center gap-1">
                  <TableRowAction
                    icon={<Eye />}
                    label="详情"
                    tooltip="详情"
                    onClick={() => onView(content)}
                  />
                  {renderTransitionActions(content)}
                  <Permission resource="api.contents.update">
                    <TableRowAction
                      icon={<Pencil />}
                      label="编辑"
                      tooltip="编辑"
                      onClick={() => onEdit(content)}
                    />
                  </Permission>
                  <Permission resource="api.contents.delete">
                    <TableRowAction
                      icon={<Trash2 />}
                      label="删除"
                      tooltip="删除"
                      className="text-destructive hover:text-destructive"
                      onClick={() => onDelete(content)}
                    />
                  </Permission>
                </div>
              </TableCell>
            </TableRow>
          ))}
        </DataTableState>
      </TableBody>
    </Table>
  );
}
