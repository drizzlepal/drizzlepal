"use client";

import { useMemo, useRef, useState } from "react";
import { cn } from "../lib/utils";
import { isJsonPathQuery, resolveJsonPathLines } from "../lib/json-path";
import { Button } from "./button";
import { Dialog, DialogContent, DialogTitle } from "./dialog";
import { Input } from "./input";
import { Tooltip, TooltipContent, TooltipTrigger } from "./tooltip";
import {
  ArrowDown,
  ArrowUp,
  CheckCircle2,
  CircleAlert,
  Maximize2,
  Minimize2,
  Search,
  Wand2,
} from "lucide-react";

export interface JsonEditorProps {
  /** Raw JSON text (the value's serialized form). */
  value: string;
  onChange?: (value: string) => void;
  readOnly?: boolean;
  placeholder?: string;
  className?: string;
  /** Fixed editor body height; content beyond it scrolls internally. */
  minHeight?: string;
}

const CODE_CLASS =
  "p-3 font-mono text-[0.8125rem] leading-6 whitespace-pre tab-size-2";

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

function highlightJson(text: string): string {
  let html = "";
  let i = 0;
  const n = text.length;
  while (i < n) {
    const ch = text.charAt(i);
    if (ch === '"') {
      let j = i + 1;
      let escaped = false;
      while (j < n) {
        const c = text.charAt(j);
        if (c === "\\" && !escaped) escaped = true;
        else if (escaped) escaped = false;
        else if (c === '"') break;
        j++;
      }
      j = j < n ? j + 1 : n;
      let k = j;
      while (k < n && (text.charAt(k) === " " || text.charAt(k) === "\t")) k++;
      const cls =
        text.charAt(k) === ":" ? "ui-json-token-key" : "ui-json-token-string";
      html += `<span class="${cls}">${escapeHtml(text.slice(i, j))}</span>`;
      i = j;
    } else if ((ch >= "0" && ch <= "9") || ch === "-") {
      let j = i + 1;
      while (j < n && /[0-9.eE+\\-]/.test(text.charAt(j))) j++;
      html += `<span class="ui-json-token-number">${escapeHtml(
        text.slice(i, j),
      )}</span>`;
      i = j;
    } else if (/[A-Za-z_]/.test(ch)) {
      let j = i + 1;
      while (j < n && /[A-Za-z0-9_]/.test(text.charAt(j))) j++;
      const word = text.slice(i, j);
      html +=
        word === "true" || word === "false" || word === "null"
          ? `<span class="ui-json-token-keyword">${escapeHtml(word)}</span>`
          : escapeHtml(word);
      i = j;
    } else if (
      ch === "{" ||
      ch === "}" ||
      ch === "[" ||
      ch === "]" ||
      ch === ":" ||
      ch === ","
    ) {
      html += `<span class="ui-json-token-punctuation">${escapeHtml(
        ch,
      )}</span>`;
      i++;
    } else {
      html += escapeHtml(ch);
      i++;
    }
  }
  return html;
}

interface ParseStatus {
  valid: boolean;
  message: string | null;
  line: number | null;
  col: number | null;
}

function locateFirstError(text: string): number | null {
  let pos = 0;
  const n = text.length;

  function skipWs(): void {
    while (
      pos < n &&
      (text.charAt(pos) === " " ||
        text.charAt(pos) === "\t" ||
        text.charAt(pos) === "\n" ||
        text.charAt(pos) === "\r")
    )
      pos++;
  }

  function parseString(): boolean {
    pos++;
    while (pos < n) {
      const c = text.charAt(pos);
      if (c === "\\") {
        pos += 2;
        continue;
      }
      if (c === '"') {
        pos++;
        return true;
      }
      pos++;
    }
    return false;
  }

  function parseDigits(): boolean {
    let any = false;
    while (pos < n && /[0-9]/.test(text.charAt(pos))) {
      any = true;
      pos++;
    }
    return any;
  }

  function parseNumber(): boolean {
    if (text.charAt(pos) === "-") pos++;
    if (!parseDigits()) return false;
    if (text.charAt(pos) === ".") {
      pos++;
      if (!parseDigits()) return false;
    }
    const e = text.charAt(pos);
    if (e === "e" || e === "E") {
      pos++;
      const sign = text.charAt(pos);
      if (sign === "+" || sign === "-") pos++;
      if (!parseDigits()) return false;
    }
    return true;
  }

  function parseObject(): boolean {
    pos++;
    skipWs();
    if (text.charAt(pos) === "}") {
      pos++;
      return true;
    }
    while (pos < n) {
      if (text.charAt(pos) !== '"' || !parseString()) return false;
      skipWs();
      if (text.charAt(pos) !== ":") return false;
      pos++;
      skipWs();
      if (!parseValue()) return false;
      skipWs();
      const c = text.charAt(pos);
      if (c === ",") {
        pos++;
        skipWs();
        continue;
      }
      return c === "}" ? (pos++, true) : false;
    }
    return false;
  }

  function parseArray(): boolean {
    pos++;
    skipWs();
    if (text.charAt(pos) === "]") {
      pos++;
      return true;
    }
    while (pos < n) {
      skipWs();
      if (!parseValue()) return false;
      skipWs();
      const c = text.charAt(pos);
      if (c === ",") {
        pos++;
        continue;
      }
      return c === "]" ? (pos++, true) : false;
    }
    return false;
  }

  function parseValue(): boolean {
    if (pos >= n) return false;
    const c = text.charAt(pos);
    if (c === "{") return parseObject();
    if (c === "[") return parseArray();
    if (c === '"') return parseString();
    if (c === "-" || /[0-9]/.test(c)) return parseNumber();
    for (const keyword of ["true", "false", "null"]) {
      if (text.startsWith(keyword, pos)) {
        pos += keyword.length;
        return true;
      }
    }
    return false;
  }

  skipWs();
  if (!parseValue()) return Math.min(pos, n);
  skipWs();
  return pos < n ? Math.min(pos, n) : null;
}

function posToLocation(
  text: string,
  pos: number,
): { line: number; col: number } {
  const before = text.slice(0, pos);
  const lines = before.split("\n");
  return { line: lines.length, col: lines[lines.length - 1]!.length + 1 };
}

function parseStatus(text: string): ParseStatus {
  if (!text.trim())
    return { valid: true, message: null, line: null, col: null };
  try {
    JSON.parse(text);
    return { valid: true, message: null, line: null, col: null };
  } catch (error) {
    const message = error instanceof Error ? error.message : String(error);
    let pos = locateFirstError(text);
    if (pos === null) {
      const match = message.match(/position (\d+)/);
      if (match) pos = Math.min(Number(match[1]), text.length);
    }
    if (pos !== null) {
      const { line, col } = posToLocation(text, pos);
      return { valid: false, message, line, col };
    }
    return { valid: false, message, line: null, col: null };
  }
}

/**
 * JSON source editor with line numbers, built-in syntax highlighting,
 * format / compress actions and live validation feedback.
 *
 * Enforces the raw-text value contract: `value` / `onChange` exchange the
 * untrimmed, unmodified JSON text (the same semantics as a text area).
 */
export function JsonEditor({
  value = "",
  onChange,
  readOnly = false,
  placeholder = "{}",
  className,
  minHeight = "14rem",
}: JsonEditorProps) {
  const highlightRef = useRef<HTMLPreElement>(null);
  const gutterRef = useRef<HTMLDivElement>(null);
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const [fullscreen, setFullscreen] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);

  const matchLines = useMemo(() => {
    if (!query) return [] as number[];
    if (isJsonPathQuery(query)) return resolveJsonPathLines(value, query);
    return value.split("\n").reduce<number[]>((acc, line, index) => {
      if (line.includes(query)) acc.push(index);
      return acc;
    }, []);
  }, [query, value]);

  const searchCount = matchLines.length;
  const activeLine =
    !query || searchCount === 0
      ? null
      : matchLines[Math.min(activeIndex, searchCount - 1)];

  const matchSet = useMemo(() => new Set(matchLines), [matchLines]);

  function scrollToLine(line: number) {
    const allLines = value.split("\n");
    requestAnimationFrame(() => {
      const ta = textareaRef.current;
      if (!ta) return;
      let start = 0;
      for (let i = 0; i < line; i++) start += allLines[i]!.length + 1;
      ta.setSelectionRange(start, Math.min(start + 1, value.length));
      const lineTop = line * 24 + 12;
      const target = Math.max(0, lineTop - ta.clientHeight / 2 + 12);
      ta.scrollTop = Math.min(
        target,
        Math.max(0, ta.scrollHeight - ta.clientHeight),
      );
    });
  }

  function gotoMatch(index: number) {
    if (searchCount === 0) return;
    const next = ((index % searchCount) + searchCount) % searchCount;
    setActiveIndex(next);
    const line = matchLines[next];
    if (line == null) return;
    scrollToLine(line);
  }

  function nextMatch() {
    gotoMatch(activeIndex + 1);
  }
  function prevMatch() {
    gotoMatch(activeIndex - 1);
  }

  const highlightedHtml = useMemo(() => {
    const out = highlightJson(value).split("\n");
    if (query) {
      out.forEach((lineHtml, i) => {
        if (!matchSet.has(i)) return;
        out[i] = `<span class="ui-json-match-line${
          i === activeLine ? " ui-json-active-line" : ""
        }">${lineHtml}</span>`;
      });
    }
    return out.join("\n");
  }, [value, query, matchSet, activeLine]);

  const status = useMemo(() => parseStatus(value), [value]);

  const lineCount = useMemo(() => value.split("\n").length, [value]);

  const lines = useMemo(
    () => Array.from({ length: lineCount }, (_, i) => i + 1),
    [lineCount],
  );

  function syncScroll(current: HTMLTextAreaElement) {
    if (highlightRef.current) {
      highlightRef.current.scrollTop = current.scrollTop;
      highlightRef.current.scrollLeft = current.scrollLeft;
    }
    if (gutterRef.current) gutterRef.current.scrollTop = current.scrollTop;
  }

  function commit(next: string) {
    if (next !== value) onChange?.(next);
  }

  function format() {
    try {
      commit(JSON.stringify(JSON.parse(value), null, 2));
    } catch {
      /* keep malformed content as-is */
    }
  }

  function compress() {
    try {
      commit(JSON.stringify(JSON.parse(value)));
    } catch {
      /* keep malformed content as-is */
    }
  }

  function handleKeyDown(event: React.KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key !== "Tab") return;
    event.preventDefault();
    const textarea = event.currentTarget;
    const { selectionStart, selectionEnd } = textarea;
    commit(value.slice(0, selectionStart) + "  " + value.slice(selectionEnd));
    requestAnimationFrame(() => {
      textarea.selectionStart = textarea.selectionEnd = selectionStart + 2;
    });
  }

  return (
    <>
      <div
        data-slot="json-editor"
        className={cn(
          "ui-editor-surface flex w-full min-w-0 flex-col overflow-hidden",
          className,
        )}
        style={{ height: minHeight }}
      >
        <div className="flex shrink-0 items-center justify-between gap-0.5 border-b border-input bg-muted/50 py-1 pl-3 pr-1">
          <span className="text-xs font-semibold uppercase tracking-[0.06em] text-muted-foreground">
            JSON
          </span>
          <div className="flex items-center gap-0.5">
            <Tooltip>
              <TooltipTrigger asChild>
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  className="h-(--control-h-sm) w-(--control-h-sm) p-0"
                  onClick={() => setFullscreen(true)}
                >
                  <Maximize2 className="size-4" />
                </Button>
              </TooltipTrigger>
              <TooltipContent side="bottom" sideOffset={8}>
                全屏编辑
              </TooltipContent>
            </Tooltip>
            {!readOnly && (
              <>
                <Tooltip>
                  <TooltipTrigger asChild>
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      className="h-(--control-h-sm) w-(--control-h-sm) p-0"
                      onClick={format}
                    >
                      <Wand2 className="size-4" />
                    </Button>
                  </TooltipTrigger>
                  <TooltipContent side="bottom" sideOffset={8}>
                    格式化
                  </TooltipContent>
                </Tooltip>
                <Tooltip>
                  <TooltipTrigger asChild>
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      className="h-(--control-h-sm) w-(--control-h-sm) p-0"
                      onClick={compress}
                    >
                      <Minimize2 className="size-4" />
                    </Button>
                  </TooltipTrigger>
                  <TooltipContent side="bottom" sideOffset={8}>
                    压缩
                  </TooltipContent>
                </Tooltip>
              </>
            )}
            <Tooltip>
              <TooltipTrigger asChild>
                <Button
                  type="button"
                  variant={searchOpen ? "secondary" : "ghost"}
                  size="sm"
                  className="h-(--control-h-sm) w-(--control-h-sm) p-0"
                  onClick={() => setSearchOpen((open) => !open)}
                >
                  <Search className="size-4" />
                </Button>
              </TooltipTrigger>
              <TooltipContent side="bottom" sideOffset={8}>
                搜索
              </TooltipContent>
            </Tooltip>
          </div>
        </div>

        {searchOpen && (
          <div className="flex shrink-0 items-center gap-1.5 border-b border-input bg-muted/40 px-3 py-1.5">
            {isJsonPathQuery(query) && (
              <span className="shrink-0 rounded-[0.25rem] bg-primary/15 px-1.5 py-0.5 text-[0.6875rem] font-semibold leading-none text-primary">
                JSONPath
              </span>
            )}
            <Input
              value={query}
              onChange={(event) => {
                const nextQuery = event.target.value;
                setQuery(nextQuery);
                setActiveIndex(0);
                if (nextQuery) {
                  let first = -1;
                  if (isJsonPathQuery(nextQuery)) {
                    first = resolveJsonPathLines(value, nextQuery)[0] ?? -1;
                  } else {
                    first = value
                      .split("\n")
                      .findIndex((line) => line.includes(nextQuery));
                  }
                  if (first >= 0) scrollToLine(first);
                }
              }}
              onKeyDown={(event) => {
                if (event.key === "Enter") {
                  event.preventDefault();
                  nextMatch();
                }
              }}
              placeholder={
                isJsonPathQuery(query)
                  ? "JSONPath：如 $.tokens.shadow 或 $..light"
                  : "搜索"
              }
              autoComplete="off"
              spellCheck={false}
              className="h-7 min-h-0 flex-1"
            />
            <Button
              type="button"
              variant="ghost"
              size="icon-sm"
              className="h-7 w-7 shrink-0 p-0"
              onClick={prevMatch}
              aria-label="上一个匹配项"
            >
              <ArrowUp className="size-4" />
            </Button>
            <Button
              type="button"
              variant="ghost"
              size="icon-sm"
              className="h-7 w-7 shrink-0 p-0"
              onClick={nextMatch}
              aria-label="下一个匹配项"
            >
              <ArrowDown className="size-4" />
            </Button>
            <span className="shrink-0 font-mono text-xs tabular-nums text-muted-foreground">
              {searchCount > 0 ? activeIndex + 1 : 0}/{searchCount}
            </span>
          </div>
        )}

        <div className="flex min-h-0 flex-1">
          <div
            ref={gutterRef}
            aria-hidden
            className={cn(
              "shrink-0 select-none overflow-hidden border-r border-input bg-muted/40 py-3",
              query ? "w-14" : "w-12",
            )}
          >
            {lines.map((n) => {
              const idx = n - 1;
              const isMatch = matchSet.has(idx);
              const isActive = idx === activeLine;
              return (
                <div
                  key={n}
                  onClick={() => {
                    scrollToLine(idx);
                    const ordinal = matchLines.indexOf(idx);
                    if (ordinal >= 0) setActiveIndex(ordinal);
                  }}
                  title={isMatch ? `匹配行 ${n}` : `第 ${n} 行`}
                  className={cn(
                    "flex cursor-pointer items-center justify-end gap-1 pr-2 text-right text-xs leading-6 text-muted-foreground/70 hover:text-foreground",
                    isMatch && "font-medium text-dp-color-brand-600/80",
                    isActive && "text-dp-color-brand-600",
                  )}
                >
                  {isMatch && (
                    <span
                      className={cn(
                        "size-1 rounded-full",
                        isActive
                          ? "bg-dp-color-brand-600"
                          : "bg-dp-color-brand-600/50",
                      )}
                    />
                  )}
                  {n}
                </div>
              );
            })}
          </div>
          <div className="relative min-h-0 min-w-0 flex-1">
            <pre
              ref={highlightRef}
              aria-hidden
              className={cn(
                CODE_CLASS,
                "pointer-events-none absolute inset-0 m-0 overflow-hidden border-0",
              )}
              dangerouslySetInnerHTML={{ __html: highlightedHtml }}
            />
            <textarea
              ref={textareaRef}
              value={value}
              onChange={(event) => commit(event.target.value)}
              onScroll={(event) => syncScroll(event.currentTarget)}
              onKeyDown={handleKeyDown}
              readOnly={readOnly}
              placeholder={placeholder}
              spellCheck={false}
              autoComplete="off"
              autoCorrect="off"
              autoCapitalize="off"
              aria-label="JSON 编辑器"
              className={cn(
                CODE_CLASS,
                "absolute inset-0 h-full w-full resize-none overflow-auto border-0 bg-transparent text-transparent caret-(--foreground) selection:bg-primary/15 outline-none focus:ring-0",
              )}
            />
          </div>
        </div>

        <div className="flex shrink-0 items-center justify-between gap-2 border-t border-input bg-muted/50 px-3 py-1.5 text-xs">
          <span className="text-muted-foreground">
            {value.length} 字符 · {lineCount} 行
          </span>
          {status.valid ? (
            <span className="flex items-center gap-1 text-dp-status-success">
              <CheckCircle2 className="size-3.5" />
              有效 JSON
            </span>
          ) : (
            <Tooltip>
              <TooltipTrigger asChild>
                <span className="flex cursor-help items-center gap-1 text-dp-status-danger">
                  <CircleAlert className="size-3.5" />
                  {status.line != null && status.col != null
                    ? `JSON 格式错误 · ${status.line}:${status.col}`
                    : "JSON 格式错误"}
                </span>
              </TooltipTrigger>
              <TooltipContent
                side="top"
                sideOffset={8}
                className="max-w-[24rem]"
              >
                <p className="text-xs">{status.message}</p>
              </TooltipContent>
            </Tooltip>
          )}
        </div>
      </div>

      <Dialog open={fullscreen} onOpenChange={setFullscreen}>
        <DialogContent
          className="flex h-[62%] max-h-[62%] w-full max-w-[62%] flex-col gap-2 p-4 sm:max-w-[62%] sm:p-5"
          aria-describedby={undefined}
        >
          <DialogTitle className="ui-dialog-title tracking-[-0.02em]">
            JSON 编辑器
          </DialogTitle>
          <JsonEditor
            value={value}
            onChange={onChange}
            readOnly={readOnly}
            placeholder={placeholder}
            minHeight="100%"
            className="min-h-0 flex-1"
          />
        </DialogContent>
      </Dialog>
    </>
  );
}
