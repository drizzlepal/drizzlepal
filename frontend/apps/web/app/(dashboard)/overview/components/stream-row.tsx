"use client";

import type { OperationLog, RuntimeLog } from "@workspace/domains-audit/domain";

interface StreamEntry {
  key: string;
  origin: "OP" | "RUN";
  occurredAt: string;
  operation?: OperationLog;
  runtime?: RuntimeLog;
}

interface StreamRowProps {
  entry: StreamEntry;
}

function occurredAtText(value: string) {
  return value.replace("T", " ").slice(0, 19);
}

/** 终端式单条事件行（追踪日志 / 系统日志）。 */
export function StreamRow({ entry }: StreamRowProps) {
  if (entry.operation) {
    const operation = entry.operation;
    const failed = operation.result === "FAIL";
    return (
      <div className="flex items-baseline gap-2 rounded-sm px-1.5 py-1 hover:bg-tel-cyan/5">
        <span className="tel-mono shrink-0 text-xs text-tel-faint">
          [{occurredAtText(entry.occurredAt)}]
        </span>
        <span
          className={`tel-mono shrink-0 text-xs font-bold ${failed ? "text-tel-coral" : "text-tel-emerald"}`}
        >
          {failed ? "401" : "200"}
        </span>
        <span className="tel-mono shrink-0 text-xs uppercase text-tel-cyan">
          {operation.method}
        </span>
        <span className="tel-mono w-0 flex-1 truncate text-xs text-tel-text">
          {operation.path ?? "-"}
        </span>
        <span className="tel-mono hidden shrink-0 text-xs text-tel-text-muted md:inline">
          {operation.username ?? "-"}
        </span>
      </div>
    );
  }
  const runtime = entry.runtime!;
  const isError = runtime.level === "ERROR";
  return (
    <div className="flex items-baseline gap-2 rounded-sm px-1.5 py-1 hover:bg-tel-cyan/5">
      <span className="tel-mono shrink-0 text-xs text-tel-faint">
        [{occurredAtText(entry.occurredAt)}]
      </span>
      <span
        className={`tel-mono shrink-0 text-xs font-bold ${isError ? "text-tel-coral" : "text-tel-amber"}`}
      >
        {isError ? "ERROR" : "WARN"}
      </span>
      <span className="tel-mono w-0 flex-1 truncate text-xs text-tel-text">
        <span className="text-tel-violet">{runtime.logger ?? "-"}</span> ·{" "}
        {runtime.message}
      </span>
    </div>
  );
}
