"use client";

import { useState, useEffect, useCallback } from "react";
import { DataTable } from "@workspace/ui/components/data-table";
import { Card, CardContent } from "@workspace/ui/components/card";
import { Button } from "@workspace/ui/components/button";
import { Confirm } from "@workspace/ui/components/confirm";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@workspace/ui/components/tabs";
import { Plus, Trash2, Download, Upload, FileIcon } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import {
  fetchFiles,
  deleteFile,
  downloadFile,
  uploadFile,
  File,
  FileFilter,
  formatFileSize,
  getFileTypeLabel,
  getFileTypeColor,
} from "@/lib/file-api";
import {
  createFileColumns,
  createFileRowActions,
} from "./components/file-table-config";

export default function FilesPage() {
  const [files, setFiles] = useState<File[]>([]);
  const [loading, setLoading] = useState(true);
  const [filters, setFilters] = useState<FileFilter>({});
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [total, setTotal] = useState(0);

  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false);
  const [deletingFile, setDeletingFile] = useState<File | null>(null);
  const [deleteConfirming, setDeleteConfirming] = useState(false);

  const [uploading, setUploading] = useState(false);
  const [fileInputRef, setFileInputRef] = useState<HTMLInputElement | null>(null);

  const loadFiles = useCallback(async () => {
    setLoading(true);
    try {
      const response = await fetchFiles({ ...filters, page, pageSize });
      setFiles(response.data || []);
      setTotal(response.total || 0);
    } catch (error) {
      console.error("Failed to fetch files:", error);
    } finally {
      setLoading(false);
    }
  }, [filters, page, pageSize]);

  useEffect(() => {
    loadFiles();
  }, [loadFiles]);

  const handleDelete = (file: File) => {
    setDeletingFile(file);
    setDeleteConfirmOpen(true);
  };

  const handleDeleteConfirm = async () => {
    if (!deletingFile) return;
    setDeleteConfirming(true);
    try {
      await deleteFile(deletingFile.id);
      await loadFiles();
      toast.success("文件删除成功");
    } catch (error) {
      console.error("Failed to delete file:", error);
      toast.error("文件删除失败");
    } finally {
      setDeleteConfirming(false);
      setDeleteConfirmOpen(false);
      setDeletingFile(null);
    }
  };

  const handleDownload = async (file: File) => {
    try {
      const blob = await downloadFile(file.id);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = file.originalName || file.fileName;
      document.body.appendChild(a);
      a.click();
      window.URL.revokeObjectURL(url);
      document.body.removeChild(a);
      toast.success("文件下载成功");
    } catch (error) {
      console.error("Failed to download file:", error);
      toast.error("文件下载失败");
    }
  };

  const handleUpload = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (!file) return;

    setUploading(true);
    try {
      await uploadFile(file);
      await loadFiles();
      toast.success("文件上传成功");
    } catch (error) {
      console.error("Failed to upload file:", error);
      toast.error("文件上传失败");
    } finally {
      setUploading(false);
      if (fileInputRef) {
        fileInputRef.value = "";
      }
    }
  };

  const triggerFileInput = () => {
    fileInputRef?.click();
  };

  return (
    <>
      <div className="container mx-auto">
        <div className="mb-6">
          <h1 className="text-2xl font-semibold mb-2">文件管理</h1>
          <p className="text-muted-foreground">
            管理您的文件，支持图片、文档、视频、音频等文件类型
          </p>
        </div>

        <div className="space-y-4">
          <Card>
            <CardContent className="space-y-4">
              <input
                type="file"
                ref={(el) => setFileInputRef(el)}
                onChange={handleUpload}
                className="hidden"
                accept="*/*"
              />
              <DataTable
                data={files}
                loading={loading}
                total={total}
                page={page}
                pageSize={pageSize}
                onPageChange={setPage}
                onPageSizeChange={setPageSize}
                onRefresh={loadFiles}
                columns={createFileColumns()}
                actions={
                  <div className="flex items-center gap-2">
                    <Button onClick={triggerFileInput} disabled={uploading}>
                      {uploading ? (
                        <>
                          <Upload className="size-4 mr-1 animate-pulse" />
                          上传中...
                        </>
                      ) : (
                        <>
                          <Plus className="size-4 mr-1" />
                          上传文件
                        </>
                      )}
                    </Button>
                  </div>
                }
                rowActions={createFileRowActions(handleDelete, handleDownload)}
              />
            </CardContent>
          </Card>
        </div>
      </div>

      <Confirm
        open={deleteConfirmOpen}
        onOpenChange={(open) => !open && setDeleteConfirmOpen(false)}
        title="确认删除"
        description={
          deletingFile
            ? `确定要删除文件 "${deletingFile.originalName}" 吗？此操作无法撤销。`
            : undefined
        }
        confirmText={deleteConfirming ? "删除中..." : "删除"}
        confirmVariant="destructive"
        onConfirm={handleDeleteConfirm}
        confirmDisabled={deleteConfirming}
      />
    </>
  );
}
