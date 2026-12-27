"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { cn } from "../lib/utils";
import { Button } from "./button";
import { ImageLightbox } from "./image-lightbox";
import {
  ChevronDown,
  ChevronRight,
  Download,
  File,
  FileAudio,
  FileImage,
  FileSpreadsheet,
  FileText,
  FileVideo,
  Loader2,
} from "lucide-react";

export interface AttachmentPreviewProps {
  url: string;
  fileName: string;
  mimeType: string;
  sizeBytes?: number;
  defaultOpen?: boolean;
  className?: string;
}

type AttachmentKind =
  | "image"
  | "video"
  | "audio"
  | "pdf"
  | "text"
  | "csv"
  | "docx"
  | "xlsx"
  | "unsupported";

const EXT_KINDS: Record<string, AttachmentKind> = {
  png: "image",
  jpg: "image",
  jpeg: "image",
  gif: "image",
  webp: "image",
  svg: "image",
  avif: "image",
  bmp: "image",
  mp4: "video",
  webm: "video",
  ogg: "video",
  mov: "video",
  mp3: "audio",
  wav: "audio",
  m4a: "audio",
  flac: "audio",
  pdf: "pdf",
  txt: "text",
  md: "text",
  markdown: "text",
  json: "text",
  xml: "text",
  csv: "csv",
  log: "text",
  js: "text",
  ts: "text",
  tsx: "text",
  css: "text",
  html: "text",
  yaml: "text",
  yml: "text",
  docx: "docx",
  doc: "docx",
  xlsx: "xlsx",
  xls: "xlsx",
  pptx: "unsupported",
  ppt: "unsupported",
};

function detectKind(mimeType: string, fileName: string): AttachmentKind {
  const mime = mimeType.toLowerCase();
  if (mime.startsWith("image/")) return "image";
  if (mime.startsWith("video/")) return "video";
  if (mime.startsWith("audio/")) return "audio";
  if (mime === "application/pdf") return "pdf";
  if (mime === "text/csv") return "csv";
  if (mime.startsWith("text/")) return "text";
  if (mime === "application/json") return "text";
  if (mime === "application/xml" || mime === "text/xml") return "text";
  if (mime === "application/javascript" || mime === "text/javascript") return "text";
  if (mime === "application/vnd.openxmlformats-officedocument.wordprocessingml.document") return "docx";
  if (mime === "application/msword") return "docx";
  if (
    mime === "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" ||
    mime === "application/vnd.ms-excel"
  )
    return "xlsx";
  if (
    mime === "application/vnd.openxmlformats-officedocument.presentationml.presentation" ||
    mime === "application/vnd.ms-powerpoint"
  )
    return "unsupported";

  const ext = fileName.toLowerCase().split(".").pop() ?? "";
  return EXT_KINDS[ext] ?? "unsupported";
}

function formatSize(sizeBytes?: number): string {
  if (!sizeBytes || sizeBytes <= 0) return "";
  const units = ["B", "KB", "MB", "GB"];
  let size = sizeBytes;
  let unit = 0;
  while (size >= 1024 && unit < units.length - 1) {
    size /= 1024;
    unit += 1;
  }
  return `${size.toFixed(unit === 0 ? 0 : 1)} ${units[unit]}`;
}

const KIND_ICONS: Record<AttachmentKind, React.ReactNode> = {
  image: <FileImage className="size-4" />,
  video: <FileVideo className="size-4" />,
  audio: <FileAudio className="size-4" />,
  pdf: <FileText className="size-4" />,
  text: <FileText className="size-4" />,
  csv: <FileSpreadsheet className="size-4" />,
  docx: <FileText className="size-4" />,
  xlsx: <FileSpreadsheet className="size-4" />,
  unsupported: <File className="size-4" />,
};

export function AttachmentPreview({
  url,
  fileName,
  mimeType,
  sizeBytes,
  defaultOpen = false,
  className,
}: AttachmentPreviewProps) {
  const kind = detectKind(mimeType, fileName);
  const [open, setOpen] = useState(defaultOpen);
  const [lightboxOpen, setLightboxOpen] = useState(false);
  const [state, setState] = useState<"idle" | "loading" | "ready" | "error">("idle");
  const docxContainerRef = useRef<HTMLDivElement>(null);
  const [html, setHtml] = useState<string | null>(null);
  const [text, setText] = useState<string | null>(null);
  const [docxBuffer, setDocxBuffer] = useState<ArrayBuffer | null>(null);

  const load = useCallback(async () => {
    setState("loading");
    setHtml(null);
    setText(null);
    setDocxBuffer(null);
    try {
      if (kind === "text") {
        const res = await fetch(url);
        if (!res.ok) throw new Error(String(res.status));
        const raw = await res.text();
        const truncated = raw.length > 500000 ? `${raw.slice(0, 500000)}\n\n…（内容过长，已截断）` : raw;
        setText(truncated);
        setState("ready");
        return;
      }
      if (kind === "csv") {
        const res = await fetch(url);
        if (!res.ok) throw new Error(String(res.status));
        const raw = await res.text();
        const XLSX = await import("xlsx");
        const workbook = XLSX.read(raw, { type: "string" });
        const first = workbook.SheetNames[0];
        const sheet = first ? workbook.Sheets[first] : undefined;
        if (!sheet) {
          setHtml("<p>（CSV 为空）</p>");
        } else {
          setHtml(XLSX.utils.sheet_to_html(sheet));
        }
        setState("ready");
        return;
      }
      if (kind === "docx" || kind === "xlsx") {
        const res = await fetch(url);
        if (!res.ok) throw new Error(String(res.status));
        const buffer = await res.arrayBuffer();
        if (kind === "docx") {
          setDocxBuffer(buffer);
          setState("ready");
        } else {
          const XLSX = await import("xlsx");
          const workbook = XLSX.read(buffer, { type: "array" });
          const first = workbook.SheetNames[0];
          const sheet = first ? workbook.Sheets[first] : undefined;
          if (!sheet) {
            setHtml("<p>（工作表为空）</p>");
          } else {
            setHtml(XLSX.utils.sheet_to_html(sheet));
          }
          setState("ready");
        }
        return;
      }
      if (kind === "unsupported") {
        setState("error");
        return;
      }
      setState("ready");
    } catch {
      setState("error");
    }
  }, [kind, url]);

  useEffect(() => {
    if (!open || kind !== "docx" || !docxBuffer || !docxContainerRef.current) return;
    let cancelled = false;
    void import("docx-preview")
      .then(({ renderAsync }) => {
        const container = docxContainerRef.current;
        if (cancelled || !container) return;
        container.innerHTML = "";
        return renderAsync(docxBuffer, container, undefined, {
          className: "docx-preview",
          inWrapper: true,
          ignoreWidth: false,
          ignoreHeight: false,
        });
      })
      .catch(() => {
        if (!cancelled) setState("error");
      });
    return () => {
      cancelled = true;
    };
  }, [docxBuffer, kind, open]);

  useEffect(() => {
    if (open && state === "idle") {
      void load();
    }
  }, [open, state, load]);

  const toggle = () => {
    const next = !open;
    setOpen(next);
    if (next && state === "idle") void load();
  };

  const sizeText = formatSize(sizeBytes);

  return (
    <div className={cn("overflow-hidden rounded-md border border-input bg-background", className)}>
      <div className="flex items-center gap-2 px-3 py-2">
        <Button
          type="button"
          variant="ghost"
          size="sm"
          className="h-(--control-h-sm) w-(--control-h-sm) p-0"
          onClick={toggle}
          aria-label={open ? "收起预览" : "展开预览"}
          title="预览"
        >
          {open ? <ChevronDown className="size-4" /> : <ChevronRight className="size-4" />}
        </Button>
        <span className="text-muted-foreground">{KIND_ICONS[kind]}</span>
        <span className="min-w-0 flex-1 truncate text-sm font-medium" title={fileName}>
          {fileName}
        </span>
        {sizeText ? (
          <span className="shrink-0 text-xs text-muted-foreground">{sizeText}</span>
        ) : null}
        <a
          href={url}
          download={fileName}
          target="_blank"
          rel="noopener noreferrer"
          title="下载"
        >
          <Button type="button" variant="ghost" size="sm" className="h-(--control-h-sm) w-(--control-h-sm) p-0">
            <Download className="size-4" />
          </Button>
        </a>
      </div>

      {open ? (
        <div className="border-t border-input">
          {state === "loading" ? (
            <div className="flex items-center justify-center gap-2 py-10 text-sm text-muted-foreground">
              <Loader2 className="size-4 animate-spin" />
              正在加载预览…
            </div>
          ) : state === "error" ? (
            <div className="flex flex-col items-center gap-3 py-10 text-center">
              <File className="size-8 text-muted-foreground" />
              <div className="space-y-1">
                <p className="text-sm font-medium">暂不支持在线预览</p>
                <p className="text-xs text-muted-foreground">
                  {kind === "unsupported"
                    ? "该文件格式暂不支持预览，请下载后查看"
                    : "文件加载失败，请下载后查看"}
                </p>
              </div>
              <a href={url} download={fileName} target="_blank" rel="noopener noreferrer">
                <Button type="button" variant="outline" size="sm">
                  <Download className="size-4" />
                  下载文件
                </Button>
              </a>
            </div>
          ) : kind === "image" ? (
            <div className="flex justify-center bg-muted/40 p-4">
              <button
                type="button"
                className="cursor-zoom-in rounded-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                onClick={() => setLightboxOpen(true)}
                aria-label={`全屏查看 ${fileName}`}
                title="点击全屏查看"
              >
                <img
                  src={url}
                  alt={fileName}
                  className="max-h-[24rem] max-w-full rounded-md object-contain"
                />
              </button>
            </div>
          ) : kind === "video" ? (
            <video controls className="max-h-[24rem] w-full bg-black" src={url} />
          ) : kind === "audio" ? (
            <div className="p-4">
              <audio controls className="w-full" src={url} />
            </div>
          ) : kind === "pdf" ? (
            <iframe
              sandbox=""
              title={fileName}
              src={url}
              className="h-[30rem] w-full"
            />
          ) : kind === "text" ? (
            <pre className="max-h-[24rem] overflow-auto whitespace-pre-wrap break-words p-4 font-mono text-xs leading-6">
              {text ?? ""}
            </pre>
          ) : kind === "docx" ? (
            <div
              ref={docxContainerRef}
              className="max-h-[30rem] overflow-auto p-4 text-sm"
            />
          ) : kind === "xlsx" || kind === "csv" ? (
            html ? (
              <div
                className="xlsx-sheet max-h-[30rem] overflow-auto p-4 text-sm"
                dangerouslySetInnerHTML={{ __html: html }}
              />
            ) : (
              <div className="py-10 text-center text-sm text-muted-foreground">
                {kind === "csv" ? "（CSV 为空）" : "（工作表为空）"}
              </div>
            )
          ) : null}
          {state === "ready" && (kind === "xlsx" || kind === "csv") ? (
            <style>{`
              .xlsx-sheet table { border-collapse: collapse; }
              .xlsx-sheet td, .xlsx-sheet th { border: 0.0625rem solid var(--border); padding: 0.25rem 0.625rem; font-size: 0.8125rem; }
              .xlsx-sheet th { background-color: var(--muted); font-weight: 600; }
            `}</style>
          ) : null}
        </div>
      ) : null}
      <ImageLightbox
        open={lightboxOpen}
        src={url}
        alt={fileName}
        onOpenChange={setLightboxOpen}
      />
    </div>
  );
}
