"use client";

import { Radio } from "lucide-react";
import type { OperationLog, RuntimeLog } from "@workspace/domains-audit/domain";

import { StreamRow } from "./stream-row";

interface StreamEntry {
  key: string;
  origin: "OP" | "RUN";
  occurredAt: string;
  operation?: OperationLog;
  runtime?: RuntimeLog;
}

interface StreamTerminalProps {
  stream: StreamEntry[];
}

/** 实时事件流终端。 */
export function StreamTerminal({ stream }: StreamTerminalProps) {
  return (
    <div
      className="tel-panel grid h-full min-h-0 gap-3 overflow-hidden p-4"
      style={{ gridTemplateRows: "auto 1fr auto" }}
    >
      <header className="flex items-center justify-between gap-3 pb-3">
        <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
          <Radio className="size-3.5 text-tel-cyan" aria-hidden />
          实时事件流
        </h2>
        <span className="flex items-center gap-1.5 tel-label text-tel-emerald">
          <span className="tel-dot bg-tel-emerald text-tel-emerald" />
          STREAMING
        </span>
      </header>
      <div className="tel-inset min-h-0 overflow-y-auto rounded-sm p-2">
        {stream.length === 0 ? (
          <p className="tel-mono py-6 text-center text-xs text-tel-faint">暂无事件</p>
        ) : null}
        {stream.map((entry) => (
          <StreamRow key={entry.key} entry={entry} />
        ))}
      </div>
      <p className="tel-label pt-2 text-right">
        BUFFER {stream.length}/40 · CLEAR VIA 日志管理
      </p>
    </div>
  );
}
