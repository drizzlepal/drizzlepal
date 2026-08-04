"use client";

import { useState, useEffect, useRef, useCallback } from "react";
import { useTheme } from "next-themes";
import { MarkdownEditor } from "@workspace/ui/components/markdown-editor";
import { MarkdownPreview } from "@workspace/ui/components/markdown-preview";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { Tabs, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { Edit, Presentation, Columns, Loader2 } from "lucide-react";
import type { Document } from "@/lib/document-api";
import { uploadFile } from "@/lib/file-api";

interface DocumentFormProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  onSubmit: (document: Omit<Document, "id" | "createdAt" | "updatedAt">) => void;
  document?: Document | null;
}

const statusOptions = [
  { value: "draft", label: "草稿" },
  { value: "published", label: "已发布" },
  { value: "archived", label: "已归档" },
];

type PreviewType = "markdown" | "slidev";

export function DocumentForm({
  open,
  onOpenChange,
  onSubmit,
  document,
}: DocumentFormProps) {
  const { theme, resolvedTheme } = useTheme();
  const editorTheme = resolvedTheme || theme || "dark";
  const isEdit = !!document;

  const [formData, setFormData] = useState({
    title: "",
    type: "markdown" as Document["type"],
    status: "draft" as Document["status"],
    content: "",
    tagIds: [] as string[],
  });

  const [previewType, setPreviewType] = useState<PreviewType>("markdown");
  const [loading, setLoading] = useState(false);
  const [uploadingImages, setUploadingImages] = useState(false);
  const tempImagesRef = useRef<Map<string, File>>(new Map());

  const handleImageUpload = useCallback(async (file: File): Promise<string> => {
    const blobUrl = URL.createObjectURL(file);
    tempImagesRef.current.set(blobUrl, file);
    return blobUrl;
  }, []);

  const uploadTempImages = useCallback(async (content: string): Promise<string> => {
    const blobUrlRegex = /!\[([^\]]*)\]\(blob:[^)]+\)/g;
    let match: RegExpExecArray | null;
    let newContent = content;
    const uploads: Promise<{ blobUrl: string; finalUrl: string; altText: string }>[] = [];

    while ((match = blobUrlRegex.exec(content)) !== null) {
      const blobUrl = match[0].match(/blob:[^)]+/)?.[0];
      const altText = match[1] || "";
      if (blobUrl && tempImagesRef.current.has(blobUrl)) {
        const file = tempImagesRef.current.get(blobUrl)!;
        uploads.push(
          uploadFile(file).then((result) => ({
            blobUrl,
            altText,
            finalUrl: `![${altText}](${result.ossUrl})`,
          }))
        );
      }
    }

    if (uploads.length === 0) return content;

    const results = await Promise.all(uploads);
    results.forEach(({ blobUrl, finalUrl }) => {
      const escapedBlobUrl = blobUrl.replace(/[()]/g, "\\$&");
      newContent = newContent.replace(
        new RegExp(`!\\[[^\\]]*\\]\\(${escapedBlobUrl}\\)`),
        finalUrl
      );
      URL.revokeObjectURL(blobUrl);
      tempImagesRef.current.delete(blobUrl);
    });

    return newContent;
  }, []);

  useEffect(() => {
    if (document) {
      setFormData({
        title: document.title,
        type: document.type,
        status: document.status,
        content: document.content || "",
        tagIds: document.tagIds || [],
      });
    } else {
      setFormData({
        title: "",
        type: "markdown",
        status: "draft",
        content: "",
        tagIds: [],
      });
    }
    tempImagesRef.current.forEach((_, url) => URL.revokeObjectURL(url));
    tempImagesRef.current.clear();
  }, [document, open]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setUploadingImages(true);

    try {
      let finalContent = formData.content;
      if (tempImagesRef.current.size > 0) {
        finalContent = await uploadTempImages(formData.content);
      }

      onSubmit({
        title: formData.title,
        type: formData.type,
        status: formData.status,
        content: finalContent,
        tagIds: formData.tagIds,
        creatorId: document?.creatorId || "",
      });
      onOpenChange(false);
    } finally {
      setLoading(false);
      setUploadingImages(false);
    }
  };

  const handleChange = (field: string, value: string | string[]) => {
    setFormData((prev) => ({ ...prev, [field]: value }));
  };

  const renderSlidevPreview = () => {
    const slides = formData.content.split(/^---$/m);
    return (
      <div className="w-full h-full space-y-4 p-4 overflow-auto">
        {slides.map((slide, index) => (
          <div
            key={index}
            className="w-full h-50 rounded-lg border border-input bg-background p-6 flex items-center justify-center"
          >
            <div className="text-center w-full">
              <MarkdownPreview
                value={slide}
                theme={resolvedTheme === "dark" ? "dark" : "light"}
              />
            </div>
          </div>
        ))}
        {slides.length === 1 && (
          <p className="text-center text-muted-foreground text-sm">
            使用 --- 分隔多个幻灯片
          </p>
        )}
      </div>
    );
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-[90vw] overflow-y-auto" style={{ overscrollBehavior: "contain" }}>
        <DialogHeader>
          <DialogTitle>{isEdit ? "编辑文档" : "新建文档"}</DialogTitle>
          <DialogDescription>
            {isEdit ? "修改文档信息" : "创建一个新的文档"}
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit} className="flex flex-col h-[85vh] justify-around gap-2.5">
          <div className="grid grid-cols-1 gap-4">
            <div className="space-y-2">
              <label htmlFor="title" className="text-sm font-medium">
                标题 <span className="text-destructive">*</span>
              </label>
              <Input
                id="title"
                value={formData.title}
                onChange={(e) => handleChange("title", e.target.value)}
                placeholder="请输入文档标题"
                required
              />
            </div>
          </div>

          {isEdit && (
            <div className="space-y-2">
              <label htmlFor="status" className="text-sm font-medium">
                状态
              </label>
              <Select
                value={formData.status}
                onValueChange={(value) =>
                  handleChange("status", value as Document["status"])
                }
              >
                <SelectTrigger id="status" className="w-40">
                  <SelectValue placeholder="选择状态" />
                </SelectTrigger>
                <SelectContent>
                  {statusOptions.map((option) => (
                    <SelectItem key={option.value} value={option.value}>
                      {option.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          )}

          <div className="flex-1 flex flex-col min-h-0">
            <div className="flex items-center justify-between mb-2">
              <label htmlFor="content" className="text-sm font-medium">
                内容
              </label>
              <Tabs
                value={previewType}
                onValueChange={(v) => setPreviewType(v as PreviewType)}
              >
                <TabsList className="h-8">
                  <TabsTrigger value="markdown" className="h-7 px-2 text-xs">
                    <Edit className="size-3 mr-1" />
                    Markdown预览
                  </TabsTrigger>
                  <TabsTrigger value="slidev" className="h-7 px-2 text-xs">
                    <Presentation className="size-3 mr-1" />
                    Slidev预览
                  </TabsTrigger>
                </TabsList>
              </Tabs>
            </div>

            <div className="flex-1 grid grid-cols-2 gap-4 min-h-0">
              <div className="flex flex-col min-h-0" data-color-mode={editorTheme}>
                <div className="flex items-center gap-2 text-xs text-muted-foreground mb-2">
                  <Edit className="size-3" />
                  <span>编辑</span>
                </div>
                <div className="flex-1 overflow-hidden rounded-md border border-input">
                  <MarkdownEditor
                    value={formData.content}
                    onChange={(val) => handleChange("content", val)}
                    placeholder="# 标题\n\n内容…"
                    minHeight="100%"
                    onImageUpload={handleImageUpload}
                  />
                </div>
              </div>

              <div className="flex flex-col min-h-0">
                <div className="flex items-center gap-2 text-xs text-muted-foreground mb-2">
                  <Columns className="size-3" />
                  <span>实时预览</span>
                </div>
                <div className="flex-1 overflow-auto rounded-md border border-input bg-background">
                  {previewType === "markdown" ? (
                    <div className="w-full p-4">
                      <MarkdownPreview
                        value={formData.content}
                        theme={resolvedTheme === "dark" ? "dark" : "light"}
                      />
                    </div>
                  ) : (
                    renderSlidevPreview()
                  )}
                </div>
              </div>
            </div>
          </div>

          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => onOpenChange(false)}
            >
              取消
            </Button>
            <Button type="submit" disabled={loading || uploadingImages}>
              {uploadingImages ? (
                <>
                  <Loader2 className="size-4 mr-2 animate-spin" />
                  上传图片中...
                </>
              ) : loading ? (
                "保存中..."
              ) : isEdit ? (
                "保存修改"
              ) : (
                "创建文档"
              )}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
