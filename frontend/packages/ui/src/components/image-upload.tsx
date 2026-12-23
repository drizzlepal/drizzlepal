"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import type { MouseEvent } from "react";
import { Upload, X, Loader2 } from "lucide-react";
import { cn } from "../lib/utils";
import { Button } from "./button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "./dialog";

export interface ImageUploadDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  onUpload: (file: File) => Promise<string>;
  onInsert?: (url: string, alt: string) => void;
}

export function ImageUploadDialog({
  open,
  onOpenChange,
  onUpload,
  onInsert,
}: ImageUploadDialogProps) {
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [preview, setPreview] = useState<string | null>(null);
  const [altText, setAltText] = useState("");
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [isFocused, setIsFocused] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (open && !selectedFile) {
      setTimeout(() => {
        containerRef.current?.focus();
        setIsFocused(true);
      }, 100);
    }
  }, [open, selectedFile]);

  const handleDoubleClick = useCallback(() => {
    fileInputRef.current?.click();
  }, []);

  const handleFileSelect = useCallback((file: File) => {
    if (!file.type.startsWith("image/")) {
      setError("请选择图片文件");
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      setError("图片大小不能超过 10MB");
      return;
    }
    setError(null);
    setSelectedFile(file);
    setAltText(file.name.replace(/\.[^/.]+$/, ""));
    const objectUrl = URL.createObjectURL(file);
    setPreview(objectUrl);
  }, []);

  useEffect(() => {
    if (!open) return;

    const handlePaste = (e: ClipboardEvent) => {
      const items = e.clipboardData?.items;
      if (!items) return;

      for (const item of items) {
        if (item.type.startsWith("image/")) {
          const file = item.getAsFile();
          if (file) {
            handleFileSelect(file);
          }
          break;
        }
      }
    };

    document.addEventListener("paste", handlePaste);
    return () => document.removeEventListener("paste", handlePaste);
  }, [open, handleFileSelect]);

  const handleDrop = useCallback(
    (e: React.DragEvent) => {
      e.preventDefault();
      const file = e.dataTransfer.files[0];
      if (file) handleFileSelect(file);
    },
    [handleFileSelect]
  );

  const handleClose = useCallback(() => {
    setSelectedFile(null);
    setPreview(null);
    setAltText("");
    setError(null);
    onOpenChange(false);
  }, [onOpenChange]);

  const handleUpload = useCallback(async () => {
    if (!selectedFile) return;
    setUploading(true);
    setError(null);
    try {
      const url = await onUpload(selectedFile);
      if (onInsert) {
        onInsert(url, altText || selectedFile.name);
      }
      handleClose();
    } catch (err) {
      const message = err instanceof Error ? err.message.trim() : "";
      setError(message || "上传失败，请重试");
    } finally {
      setUploading(false);
    }
  }, [selectedFile, onUpload, onInsert, altText, handleClose]);

  return (
    <Dialog open={open} onOpenChange={handleClose}>
      <DialogContent className="sm:max-w-125">
        <DialogHeader>
          <DialogTitle>上传图片</DialogTitle>
        <DialogDescription>
          单击获取焦点后按 Ctrl+V 粘贴，双击选择文件，或拖拽图片到此处
        </DialogDescription>
        </DialogHeader>

        <div className="space-y-4">
          <div
            ref={containerRef}
            tabIndex={0}
            className={cn(
              "ui-image-dropzone p-8 text-center cursor-pointer transition-all outline-none",
              "hover:border-primary/50",
              isFocused ? "border-primary ring-2 ring-primary/20" : "border-input",
              selectedFile ? "border-success bg-success/5" : ""
            )}
            onClick={() => containerRef.current?.focus()}
            onDoubleClick={handleDoubleClick}
            onDrop={handleDrop}
            onDragOver={(e) => e.preventDefault()}
            onFocus={() => setIsFocused(true)}
            onBlur={() => setIsFocused(false)}
          >
            <input
              ref={fileInputRef}
              type="file"
              accept="image/*"
              className="hidden"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (file) handleFileSelect(file);
              }}
            />
            {preview ? (
              <div className="relative">
                <img
                  src={preview}
                  alt={altText}
                  className="max-h-64 mx-auto rounded"
                />
                <Button
                  variant="secondary"
                  size="sm"
                  className="absolute top-2 right-2"
                  onClick={(e: MouseEvent<HTMLButtonElement>) => {
                    e.stopPropagation();
                    setSelectedFile(null);
                    setPreview(null);
                  }}
                >
                  <X className="size-4" />
                </Button>
              </div>
            ) : (
              <div className="space-y-2">
                <Upload className="mx-auto size-10 text-muted-foreground" />
                <p className="text-sm text-muted-foreground">
                  单击此处 → Ctrl+V 粘贴图片
                </p>
                <p className="text-xs text-muted-foreground">
                  双击选择文件 | 拖拽图片 | 支持 PNG、JPG、GIF、WebP，最大 10MB
                </p>
              </div>
            )}
          </div>

          {selectedFile && (
            <div className="space-y-2">
              <label className="text-sm font-medium">图片描述</label>
              <input
                type="text"
                value={altText}
                onChange={(e) => setAltText(e.target.value)}
                placeholder="输入图片描述（可选）"
                className="ui-control-surface w-full px-3 py-2"
              />
            </div>
          )}

          {error && (
            <p className="text-sm text-destructive">{error}</p>
          )}
        </div>

        <DialogFooter>
          <Button variant="outline" onClick={handleClose}>
            取消
          </Button>
          <Button
            onClick={handleUpload}
            disabled={!selectedFile || uploading}
          >
            {uploading ? (
              <>
                <Loader2 className="size-4 mr-2 animate-spin" />
                上传中...
              </>
            ) : (
              <>
                <Upload className="size-4 mr-2" />
                上传并插入
              </>
            )}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
