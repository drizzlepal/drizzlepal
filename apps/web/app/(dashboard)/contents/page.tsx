"use client";

import { useState, useEffect, useCallback } from "react";
import { DataTable } from "@workspace/ui/components/data-table";
import { Card, CardContent } from "@workspace/ui/components/card";
import { Button } from "@workspace/ui/components/button";
import { Confirm } from "@workspace/ui/components/confirm";
import { LucideIcon, FileText, Plus, Pencil, Trash2, Send, FolderOpen, Files } from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";
import { toast } from "@workspace/ui/lib/sonner";
import {
  fetchDocuments,
  createDocument,
  updateDocument,
  deleteDocument,
  publishDocument,
  getDocumentById,
  Document,
  DocumentFilter,
} from "@/lib/document-api";
import {
  fetchFiles,
  deleteFile,
  downloadFile,
  uploadFile,
  File,
  FileFilter,
} from "@/lib/file-api";
import {
  createDocumentColumns,
  createDocumentRowActions,
} from "./components/document-table-config";
import {
  createFileColumns,
  createFileRowActions,
} from "../files/components/file-table-config";
import { DocumentForm } from "./components/document-form";

type ContentTab = "documents" | "files";

interface NavItem {
  id: ContentTab;
  label: string;
  description: string;
  icon: LucideIcon;
}

const navItems: NavItem[] = [
  { 
    id: "documents", 
    label: "文档", 
    description: "Markdown 文档",
    icon: FileText 
  },
  { 
    id: "files", 
    label: "文档附件", 
    description: "图片、视频、音频、文档",
    icon: Files 
  },
];

export default function ContentsPage() {
  const [activeTab, setActiveTab] = useState<ContentTab>("documents");

  const [documents, setDocuments] = useState<Document[]>([]);
  const [files, setFiles] = useState<File[]>([]);
  const [loading, setLoading] = useState(true);
  const [docFilters] = useState<DocumentFilter>({});
  const [fileFilters] = useState<FileFilter>({});
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [total, setTotal] = useState(0);

  const [formOpen, setFormOpen] = useState(false);
  const [editingDocument, setEditingDocument] = useState<Document | null>(null);

  const [selectedDocuments, setSelectedDocuments] = useState<Document[]>([]);

  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false);
  const [deletingDocument, setDeletingDocument] = useState<Document | null>(null);
  const [deletingFile, setDeletingFile] = useState<File | null>(null);
  const [deleteConfirming, setDeleteConfirming] = useState(false);

  const [uploading, setUploading] = useState(false);
  const [fileInputRef, setFileInputRef] = useState<HTMLInputElement | null>(null);

  const loadDocuments = useCallback(async () => {
    setLoading(true);
    try {
      const response = await fetchDocuments({ ...docFilters, page, pageSize });
      setDocuments(response.data || []);
      setTotal(response.total || 0);
    } catch (error) {
      console.error("Failed to fetch documents:", error);
    } finally {
      setLoading(false);
    }
  }, [docFilters, page, pageSize]);

  const loadFiles = useCallback(async () => {
    setLoading(true);
    try {
      const response = await fetchFiles({ ...fileFilters, page, pageSize });
      setFiles(response.data || []);
      setTotal(response.total || 0);
    } catch (error) {
      console.error("Failed to fetch files:", error);
    } finally {
      setLoading(false);
    }
  }, [fileFilters, page, pageSize]);

  useEffect(() => {
    if (activeTab === "documents") {
      loadDocuments();
    } else {
      loadFiles();
    }
  }, [activeTab, loadDocuments, loadFiles]);

  const handleCreate = () => {
    setEditingDocument(null);
    setFormOpen(true);
  };

  const handleEdit = async (document: Document) => {
    const fullDocument = await getDocumentById(document.id);
    setEditingDocument(fullDocument);
    setFormOpen(true);
  };

  const handleFormSubmit = async (
    documentData: Omit<Document, "id" | "createdAt" | "updatedAt">,
  ) => {
    try {
      if (editingDocument) {
        await updateDocument(editingDocument.id, documentData);
      } else {
        await createDocument(documentData);
      }
      await loadDocuments();
      setFormOpen(false);
    } catch (error) {
      console.error("Failed to save document:", error);
    }
  };

  const handleDelete = (document: Document) => {
    setDeletingDocument(document);
    setDeleteConfirmOpen(true);
  };

  const handleDeleteConfirm = async () => {
    if (!deletingDocument) return;
    setDeleteConfirming(true);
    try {
      await deleteDocument(deletingDocument.id);
      await loadDocuments();
      toast.success("文档删除成功");
    } catch (error) {
      console.error("Failed to delete document:", error);
      toast.error("文档删除失败");
    } finally {
      setDeleteConfirming(false);
      setDeleteConfirmOpen(false);
      setDeletingDocument(null);
    }
  };

  const handlePublish = async (document: Document) => {
    try {
      await publishDocument(document.id);
      await loadDocuments();
      toast.success("发布成功");
    } catch (error) {
      console.error("Failed to publish document:", error);
    }
  };

  const handleFileDelete = (file: File) => {
    setDeletingFile(file);
    setDeleteConfirmOpen(true);
  };

  const handleFileDeleteConfirm = async () => {
    if (!deletingFile) return;
    setDeleteConfirming(true);
    try {
      await deleteFile(deletingFile.id);
      await loadFiles();
      toast.success("文档附件删除成功");
    } catch (error) {
      console.error("Failed to delete file:", error);
      toast.error("文档附件删除失败");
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
      toast.success("文档附件下载成功");
    } catch (error) {
      console.error("Failed to download file:", error);
      toast.error("文档附件下载失败");
    }
  };

  const handleUpload = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (!file) return;

    setUploading(true);
    try {
      await uploadFile(file);
      await loadFiles();
      toast.success("文档附件上传成功");
    } catch (error) {
      console.error("Failed to upload file:", error);
      toast.error("文档附件上传失败");
    } finally {
      setUploading(false);
      if (fileInputRef) {
        fileInputRef.value = "";
      }
    }
  };

  const currentNav = navItems.find((item) => item.id === activeTab);
  const Icon = currentNav?.icon || FileText;

  return (
    <>
      <div className="container mx-auto">
        <div className="flex gap-8">
          <aside className="w-56 shrink-0">
            <div className="sticky top-20 space-y-6">
              <div>
                <h2 className="text-lg font-semibold mb-4 px-1">内容管理</h2>
                <nav className="space-y-1">
                  {navItems.map((item) => {
                    const ItemIcon = item.icon;
                    const isActive = activeTab === item.id;
                    return (
                      <button
                        key={item.id}
                        onClick={() => setActiveTab(item.id)}
                        className={cn(
                          "w-full flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-all group relative",
                          isActive
                            ? "bg-primary/10 text-primary"
                            : "text-muted-foreground hover:bg-muted hover:text-foreground",
                        )}
                      >
                        {isActive && (
                          <span className="absolute left-0 top-1/2 -translate-y-1/2 w-1 h-6 bg-primary rounded-r-full" />
                        )}
                        <ItemIcon className={cn("size-5", isActive && "text-primary")} />
                        <div className="flex flex-col items-start">
                          <span>{item.label}</span>
                          <span className={cn("text-xs font-normal", isActive ? "text-primary/70" : "text-muted-foreground/60")}>
                            {item.description}
                          </span>
                        </div>
                      </button>
                    );
                  })}
                </nav>
              </div>
            </div>
          </aside>

          <main className="flex-1 min-w-0">
            <div className="mb-6">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-2 rounded-lg bg-primary/10">
                  <Icon className="size-6 text-primary" />
                </div>
                <h1 className="text-2xl font-semibold">{currentNav?.label}</h1>
              </div>
              <p className="text-muted-foreground ml-13">
                {currentNav?.description}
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
                    aria-label="上传文档附件"
                  />
                  {activeTab === "documents" ? (
                    <DataTable
                      data={documents}
                      loading={loading}
                      total={total}
                      page={page}
                      pageSize={pageSize}
                      onPageChange={setPage}
                      onPageSizeChange={setPageSize}
                      onRefresh={loadDocuments}
                      columns={createDocumentColumns()}
                      onSelectionChange={setSelectedDocuments}
                      actions={
                        <div className="flex items-center gap-2">
                          <Button onClick={handleCreate}>
                            <Plus className="size-4 mr-1" />
                            新建文档
                          </Button>
                        </div>
                      }
                      rowActions={createDocumentRowActions(
                        handleEdit,
                        handleDelete,
                        handlePublish,
                      )}
                    />
                  ) : (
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
                          <Button onClick={() => fileInputRef?.click()} disabled={uploading}>
                            {uploading ? (
                              <>
                                <Plus className="size-4 mr-1 animate-pulse" />
                                上传中...
                              </>
                            ) : (
                              <>
                                <Plus className="size-4 mr-1" />
                                上传文档附件
                              </>
                            )}
                          </Button>
                        </div>
                      }
                      rowActions={createFileRowActions(handleFileDelete, handleDownload)}
                    />
                  )}
                </CardContent>
              </Card>
            </div>
          </main>
        </div>
      </div>

      <Confirm
        open={deleteConfirmOpen}
        onOpenChange={(open) => !open && setDeleteConfirmOpen(false)}
        title={activeTab === "documents" ? "确认删除文档" : "确认删除文档附件"}
        description={
          deletingDocument
            ? `确定要删除文档 "${deletingDocument.title}" 吗？此操作无法撤销。`
            : deletingFile
            ? `确定要删除文档附件 "${deletingFile.originalName}" 吗？此操作无法撤销。`
            : undefined
        }
        confirmText={deleteConfirming ? "删除中..." : "删除"}
        confirmVariant="destructive"
        onConfirm={activeTab === "documents" ? handleDeleteConfirm : handleFileDeleteConfirm}
        confirmDisabled={deleteConfirming}
      />

      <DocumentForm
        open={formOpen}
        onOpenChange={setFormOpen}
        onSubmit={handleFormSubmit}
        document={editingDocument}
      />
    </>
  );
}
