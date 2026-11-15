"use client";

import type { OperationLog, RuntimeLog } from "@workspace/domains-audit/domain";

import { LoginHealth } from "./login-health";
import { RuntimeHealth } from "./runtime-health";
import { StreamTerminal } from "./stream-terminal";

interface RightColumnProps {
  auditSuccessRate: number | null;
  regionTotals: {
    provinces: number;
    cities: number;
  };
  avgCostMs: number | null;
  errorCount: number;
  runtimeTotal: number;
  levelStats: Map<string, number>;
  runtimeLogs: RuntimeLog[];
  stream: Array<{
    key: string;
    origin: "OP" | "RUN";
    occurredAt: string;
    operation?: OperationLog;
    runtime?: RuntimeLog;
  }>;
}

/** 右侧四列：登录健康 + 运行健康 + 实时事件流。 */
export function RightColumn({
  auditSuccessRate,
  regionTotals,
  avgCostMs,
  errorCount,
  runtimeTotal,
  levelStats,
  runtimeLogs,
  stream,
}: RightColumnProps) {
  return (
    <div
      className="grid min-h-0 gap-3 xl:col-span-4"
      style={{ gridTemplateRows: "auto auto 1fr" }}
    >
      <LoginHealth
        percentage={auditSuccessRate}
        provinces={regionTotals.provinces}
        cities={regionTotals.cities}
        avgCostMs={avgCostMs}
        errorCount={errorCount}
      />
      <RuntimeHealth
        runtimeTotal={runtimeTotal}
        levelStats={levelStats}
        runtimeLogs={runtimeLogs}
      />
      <StreamTerminal stream={stream} />
    </div>
  );
}
