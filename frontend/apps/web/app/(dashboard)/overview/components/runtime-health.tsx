"use client";

import type { RuntimeLog } from "@workspace/domains-audit/domain";

import { HealthLevelRow } from "./health-level-row";

interface RuntimeHealthProps {
  runtimeTotal: number;
  levelStats: Map<string, number>;
  runtimeLogs: RuntimeLog[];
}

/** 运行健康等级分布 + 最近错误。 */
export function RuntimeHealth({
  runtimeTotal,
  levelStats,
  runtimeLogs,
}: RuntimeHealthProps) {
  return (
    <section
      className="tel-panel grid min-h-[16rem] gap-3 p-4"
      style={{ gridTemplateRows: "auto 1fr auto" }}
    >
      <header className="flex items-center justify-between gap-3 mb-2">
        <h3 className="tel-mono text-xs font-semibold uppercase tracking-[0.08em] text-tel-text">
          运行健康
        </h3>
        <span className="tel-metric text-xs text-tel-text">
          {runtimeTotal}
        </span>
      </header>
      <div className="space-y-2 overflow-hidden min-h-0">
        {runtimeTotal === 0 ? (
          <p className="tel-mono py-6 text-center text-xs text-tel-faint">
            暂无系统日志
          </p>
        ) : (
          <>
            <HealthLevelRow
              level="ERROR"
              count={levelStats.get("ERROR") ?? 0}
              tone="text-tel-coral"
            />
            <HealthLevelRow
              level="WARN"
              count={levelStats.get("WARN") ?? 0}
              tone="text-tel-amber"
            />
            <HealthLevelRow
              level="INFO"
              count={levelStats.get("INFO") ?? 0}
              tone="text-tel-emerald"
            />
          </>
        )}
      </div>
      <div className="mt-2 pt-2 border-t border-white/5">
        <p className="tel-label text-[0.6rem]">RECENT ERRORS</p>
        {runtimeTotal === 0 ? null : (
          <ul className="space-y-1">
            {runtimeLogs
              .filter((r) => r.level === "ERROR")
              .slice(0, 3)
              .map((r) => (
                <li
                  key={String(r.id)}
                  className="tel-mono text-xs text-tel-faint truncate"
                >
                  {r.logger ?? "-"} · {r.message}
                </li>
              ))}
          </ul>
        )}
      </div>
    </section>
  );
}
