"use client";

import * as React from "react";
import { Document, Page, pdfjs } from "react-pdf";
import { Button } from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import {
  ChevronLeft,
  ChevronRight,
  Maximize,
  Minimize,
  Download,
  RotateCcw,
  ZoomIn,
  ZoomOut,
} from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { cn } from "@workspace/ui/lib/utils";

// pdfjs worker
if (typeof window !== "undefined") {
  pdfjs.GlobalWorkerOptions.workerSrc = `//cdnjs.cloudflare.com/ajax/libs/pdf.js/${pdfjs.version}/pdf.worker.min.mjs`;
}

export interface ResumeFileViewerProps {
  /** 简历 ID */
  resumeId: string;
  /** 附件 ID（PDF 或已转换的 PDF） */
  attachmentId: string;
  /** 文件名（用于下载） */
  fileName?: string;
  /** 是否直接打开全屏 */
  defaultFullscreen?: boolean;
}

export function ResumePdfViewer({
  resumeId,
  attachmentId,
  fileName = "resume.pdf",
  defaultFullscreen = false,
}: ResumeFileViewerProps) {
  const [numPages, setNumPages] = React.useState<number | null>(null);
  const [pageNumber, setPageNumber] = React.useState(1);
  const [scale, setScale] = React.useState(1);
  const [rotation, setRotation] = React.useState(0);
  const [fullscreen, setFullscreen] = React.useState(defaultFullscreen);
  const [error, setError] = React.useState<string | null>(null);

  const onDocumentLoadSuccess = React.useCallback((pdf: pdfjs.PDFDocumentProxy) => {
    setNumPages(pdf.numPages);
    setError(null);
  }, []);

  const onDocumentLoadError = React.useCallback((err: Error) => {
    setError(err.message || "PDF 加载失败");
    toast.error("PDF 加载失败", { description: err.message });
  }, []);

  const zoomIn = React.useCallback(() => setScale((s) => Math.min(3, s + 0.2)), []);
  const zoomOut = React.useCallback(() => setScale((s) => Math.max(0.5, s - 0.2)), []);
  const resetZoom = React.useCallback(() => setScale(1), []);
  const rotate = React.useCallback(() => setRotation((r) => (r + 90) % 360), []);

  const handleDownload = React.useCallback(async () => {
    try {
      const res = await fetch(`/api/resumes/${resumeId}/attachments/${attachmentId}/raw`, {
        credentials: "include",
      });
      if (!res.ok) throw new Error("下载失败");
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = fileName;
      a.click();
      URL.revokeObjectURL(url);
    } catch {
      toast.error("下载失败");
    }
  }, [resumeId, attachmentId, fileName]);

  const toggleFullscreen = React.useCallback(() => setFullscreen((f) => !f), []);

  // 全屏时渲染 Dialog，非全屏直接渲染
  const viewer = (
    <div className={cn("flex flex-col gap-4", fullscreen && "fixed inset-0 z-50 bg-background")}>
      {!fullscreen && (
        <div className="flex items-center justify-between border-b border-border pb-2">
          <h3 className="text-sm font-medium truncate">简历预览</h3>
          <div className="flex items-center gap-2">
            <Button
              variant="ghost"
              size="sm"
              onClick={zoomOut}
              disabled={scale <= 0.5}
              aria-label="缩小"
            >
              <ZoomOut className="h-4 w-4" />
            </Button>
            <span className="w-16 text-center text-xs">
              {Math.round(scale * 100)}%
            </span>
            <Button
              variant="ghost"
              size="sm"
              onClick={zoomIn}
              disabled={scale >= 3}
              aria-label="放大"
            >
              <ZoomIn className="h-4 w-4" />
            </Button>
            <Button
              variant="ghost"
              size="sm"
              onClick={resetZoom}
              aria-label="重置缩放"
            >
              <RotateCcw className="h-4 w-4" />
            </Button>
            <Button
              variant="ghost"
              size="sm"
              onClick={rotate}
              aria-label="旋转"
            >
              <RotateCcw className="h-4 w-4" />
            </Button>
            <Button
              variant="ghost"
              size="sm"
              onClick={handleDownload}
              aria-label="下载"
            >
              <Download className="h-4 w-4" />
            </Button>
            <Button
              variant="ghost"
              size="sm"
              onClick={toggleFullscreen}
              aria-label={fullscreen ? "退出全屏" : "全屏"}
            >
              {fullscreen ? <Minimize className="h-4 w-4" /> : <Maximize className="h-4 w-4" />}
            </Button>
          </div>
        </div>
      )}

      <div
        className={cn(
          "flex-1 overflow-auto flex items-center justify-center p-4",
          fullscreen && "bg-background"
        )}
      >
        {error && (
          <div className="flex flex-col items-center gap-2 text-destructive">
            <p>PDF 加载失败：{error}</p>
            <Button variant="outline" onClick={() => window.location.reload()}>
              刷新重试
            </Button>
          </div>
        )}

        {!error && (
          <Document
            file={`/api/resumes/${resumeId}/attachments/${attachmentId}/raw`}
            onLoadSuccess={onDocumentLoadSuccess}
            onLoadError={onDocumentLoadError}
            loading={<div className="flex items-center justify-center h-64">加载中…</div>}
            options={{ enableXfa: true }}
          >
            <Page
              pageNumber={pageNumber}
              scale={scale}
              rotate={rotation}
              renderTextLayer={false}
              renderAnnotationLayer={false}
            />
          </Document>
        )}

        {numPages && numPages > 1 && (
          <div className="flex items-center justify-center gap-2 pt-2">
            <Button
              variant="outline"
              size="sm"
              onClick={() => setPageNumber((p) => Math.max(1, p - 1))}
              disabled={pageNumber <= 1}
              aria-label="上一页"
            >
              <ChevronLeft className="h-4 w-4" />
            </Button>
            <span className="text-sm font-mono">
              {pageNumber} / {numPages}
            </span>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                if (numPages) setPageNumber((p) => Math.min(numPages, p + 1));
              }}
              disabled={numPages ? pageNumber >= numPages : true}
              aria-label="下一页"
            >
              <ChevronRight className="h-4 w-4" />
            </Button>
          </div>
        )}
      </div>
    </div>
  );

  if (fullscreen) {
    return (
      <Dialog open={true} onOpenChange={() => setFullscreen(false)}>
        <DialogContent className="max-w-none m-0 p-0 h-full w-full">
          <DialogHeader className="border-none p-0">
            <DialogTitle className="sr-only">简历全屏预览</DialogTitle>
          </DialogHeader>
          {viewer}
        </DialogContent>
      </Dialog>
    );
  }

  return viewer;
}
