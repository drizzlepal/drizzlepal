"use client";

import * as React from "react";
import {
  DatabaseBackup,
  Download,
  FileArchive,
  Loader2,
  Trash2,
  Upload,
} from "lucide-react";

import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import { Button } from "@workspace/ui/components/button";
import { useConfirm } from "@workspace/ui/components/confirm";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { formatDateTime, parseDateTime } from "@workspace/commons/utils/date";

import { useHasResource } from "@/components/permission";
import type { SystemBackupRecord } from "@/lib/client/apis/system-backup-api";
import {
  deleteSystemBackup,
  exportSystemBackup,
  fetchSystemBackupDownload,
  fetchSystemBackups,
  importStoredSystemBackup,
  importSystemBackupFile,
} from "@/lib/client/apis/system-backup-api";

const BACKUP_EXPORT_RESOURCE = "button.admin.system-backups.export";
const BACKUP_IMPORT_RESOURCE = "button.admin.system-backups.import";
const BACKUP_DELETE_RESOURCE = "button.admin.system-backups.delete";

/** 导入是覆盖式操作，确认文案必须点明「覆盖同主键、不删除多余数据」。 */
const IMPORT_CONFIRM_TITLE = "导入备份";
const IMPORT_CONFIRM_DESCRIPTION =
  "导入将以备份内容覆盖同主键数据（不删除库中多余数据），与备份不一致的同记录会被备份内容替换。确定继续吗？";

export function SystemBackupPanel() {
  const canExport = useHasResource(BACKUP_EXPORT_RESOURCE);
  const canImport = useHasResource(BACKUP_IMPORT_RESOURCE);
  const canDelete = useHasResource(BACKUP_DELETE_RESOURCE);
  const { confirm, ConfirmDialog } = useConfirm();

  const [records, setRecords] = React.useState<SystemBackupRecord[]>([]);
  const [loading, setLoading] = React.useState(false);
  const [exporting, setExporting] = React.useState(false);
  const [importingId, setImportingId] = React.useState<string | null>(null);
  const [deletingId, setDeletingId] = React.useState<string | null>(null);
  const fileInputRef = React.useRef<HTMLInputElement>(null);

  const load = React.useCallback(async () => {
    setLoading(true);
    try {
      setRecords(await fetchSystemBackups());
    } catch (error) {
      toast.error("加载备份列表失败", { description: getErrorMessage(error) });
    } finally {
      setLoading(false);
    }
  }, []);

  React.useEffect(() => {
    load().catch(() => undefined);
  }, [load]);

  const handleExport = async () => {
    setExporting(true);
    try {
      const record = await exportSystemBackup();
      toast.success("备份已创建", {
        description: record?.fileName
          ? `${record.fileName} · ${formatFileSize(record.fileSize)}`
          : undefined,
      });
      await load();
    } catch (error) {
      toast.error("备份失败", { description: getErrorMessage(error) });
    } finally {
      setExporting(false);
    }
  };

  const handleDownload = async (record: SystemBackupRecord) => {
    try {
      const info = await fetchSystemBackupDownload(record.id);
      const anchor = document.createElement("a");
      anchor.href = info.url;
      anchor.download = info.fileName || record.fileName;
      anchor.rel = "noopener noreferrer";
      document.body.appendChild(anchor);
      anchor.click();
      anchor.remove();
    } catch (error) {
      toast.error("获取下载地址失败", { description: getErrorMessage(error) });
    }
  };

  const runImport = async (
    key: string,
    fileName: string,
    perform: () => Promise<{
      tableCount: number;
      statementCount: number;
      objectCount: number;
      durationMs: number;
    }>,
  ) => {
    const ok = await confirm({
      title: IMPORT_CONFIRM_TITLE,
      description: `导入「${fileName}」${IMPORT_CONFIRM_DESCRIPTION}`,
      confirmVariant: "destructive",
      confirmText: "导入",
    });
    if (!ok) return;

    setImportingId(key);
    try {
      const result = await perform();
      toast.success("备份导入完成", {
        description: `${result.tableCount} 张表 · ${result.statementCount} 条语句 · ${result.objectCount} 个对象 · 用时 ${result.durationMs} ms`,
      });
      await load();
    } catch (error) {
      toast.error("导入失败", { description: getErrorMessage(error) });
    } finally {
      setImportingId(null);
    }
  };

  const handleImportStored = (record: SystemBackupRecord) =>
    runImport(record.id, record.fileName, () =>
      importStoredSystemBackup(record.id),
    );

  const handleFileChange = async (
    event: React.ChangeEvent<HTMLInputElement>,
  ) => {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file) return;
    if (!file.name.toLowerCase().endsWith(".zip")) {
      toast.error("仅支持 .zip 格式的备份文件");
      return;
    }
    await runImport("local-file", file.name, () =>
      importSystemBackupFile(file),
    );
  };

  const handleDelete = async (record: SystemBackupRecord) => {
    const ok = await confirm({
      title: "删除备份",
      description: `确定删除备份「${record.fileName}」吗？此操作无法撤销。`,
      confirmVariant: "destructive",
      confirmText: "删除",
    });
    if (!ok) return;

    setDeletingId(record.id);
    try {
      await deleteSystemBackup(record.id);
      toast.success("备份已删除");
      await load();
    } catch (error) {
      toast.error("删除失败", { description: getErrorMessage(error) });
    } finally {
      setDeletingId(null);
    }
  };

  const actionPending =
    exporting || importingId !== null || deletingId !== null;

  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <div className="flex items-center gap-2 border-b border-border px-4 py-2">
        <span className="text-[0.8125rem] font-medium">数据备份</span>
        <span className="text-[0.75rem] text-muted-foreground">
          {loading ? "加载中…" : `${records.length} 份备份`}
        </span>

        <div className="ml-auto flex items-center gap-2">
          {canImport && (
            <>
              <input
                ref={fileInputRef}
                type="file"
                accept=".zip"
                className="hidden"
                onChange={(event) => {
                  handleFileChange(event).catch(() => undefined);
                }}
              />
              <Button
                type="button"
                size="sm"
                variant="outline"
                disabled={actionPending}
                onClick={() => fileInputRef.current?.click()}
              >
                <Upload className="size-3.5" />
                导入本地备份
              </Button>
            </>
          )}
          {canExport && (
            <Button
              type="button"
              size="sm"
              disabled={actionPending}
              onClick={() => {
                handleExport().catch(() => undefined);
              }}
            >
              {exporting ? (
                <Loader2 className="size-3.5 animate-spin" />
              ) : (
                <DatabaseBackup className="size-3.5" />
              )}
              {exporting ? "备份中…" : "立即备份"}
            </Button>
          )}
        </div>
      </div>

      <div className="min-h-0 flex-1 overflow-auto">
        <Table containerClassName="h-full">
          <TableHeader>
            <TableRow>
              <TableHead>文件名</TableHead>
              <TableHead>大小</TableHead>
              <TableHead>表数</TableHead>
              <TableHead>行数</TableHead>
              <TableHead>对象数</TableHead>
              <TableHead>创建时间</TableHead>
              <TableHead className="text-right" fixedRight>
                操作
              </TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <DataTableState
              loading={loading}
              isEmpty={records.length === 0}
              colSpan={7}
              emptyTitle="暂无备份"
              emptyDescription="点击「立即备份」创建第一份系统数据备份，或从本地导入已有的 zip 备份文件。"
              emptyIcon={<FileArchive className="text-muted-foreground" />}
            >
              {records.map((record) => {
                const rowImporting = importingId === record.id;
                const rowDeleting = deletingId === record.id;
                const rowPending = rowImporting || rowDeleting;
                return (
                  <TableRow key={record.id}>
                    <TableCell
                      className="font-mono text-[0.75rem]"
                      title={record.fileName}
                    >
                      {record.fileName}
                    </TableCell>
                    <TableCell>{formatFileSize(record.fileSize)}</TableCell>
                    <TableCell>{record.tableCount}</TableCell>
                    <TableCell>{record.rowCount}</TableCell>
                    <TableCell>{record.objectCount}</TableCell>
                    <TableCell className="text-muted-foreground">
                      {formatCreatedAt(record.createdAt)}
                    </TableCell>
                    <TableCell fixedRight>
                      <div className="flex items-center justify-end gap-1">
                        <Button
                          type="button"
                          variant="ghost"
                          size="sm"
                          className="h-7 px-1.5"
                          title="下载"
                          disabled={rowPending}
                          onClick={() => {
                            handleDownload(record).catch(() => undefined);
                          }}
                        >
                          <Download className="size-3" />
                          下载
                        </Button>
                        {canImport && (
                          <Button
                            type="button"
                            variant="ghost"
                            size="sm"
                            className="h-7 px-1.5"
                            title="导入"
                            disabled={rowPending}
                            onClick={() => {
                              handleImportStored(record).catch(() => undefined);
                            }}
                          >
                            {rowImporting ? (
                              <Loader2 className="size-3 animate-spin" />
                            ) : (
                              <Upload className="size-3" />
                            )}
                            导入
                          </Button>
                        )}
                        {canDelete && (
                          <Button
                            type="button"
                            variant="ghost"
                            size="sm"
                            className="h-7 px-1.5 text-destructive hover:text-destructive"
                            title="删除"
                            disabled={rowPending}
                            onClick={() => {
                              handleDelete(record).catch(() => undefined);
                            }}
                          >
                            {rowDeleting ? (
                              <Loader2 className="size-3 animate-spin" />
                            ) : (
                              <Trash2 className="size-3" />
                            )}
                            删除
                          </Button>
                        )}
                      </div>
                    </TableCell>
                  </TableRow>
                );
              })}
            </DataTableState>
          </TableBody>
        </Table>
      </div>

      <ConfirmDialog />
    </div>
  );
}

const FILE_SIZE_UNITS = ["B", "KB", "MB", "GB", "TB"];

function formatFileSize(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return "-";
  let size = bytes;
  let unit = 0;
  while (size >= 1024 && unit < FILE_SIZE_UNITS.length - 1) {
    size /= 1024;
    unit += 1;
  }
  return `${size.toFixed(unit === 0 ? 0 : 1)} ${FILE_SIZE_UNITS[unit]}`;
}

function formatCreatedAt(value: string): string {
  const date = parseDateTime(value);
  if (Number.isNaN(date.getTime())) return value || "-";
  return formatDateTime(date);
}
