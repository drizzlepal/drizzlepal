"use client";

interface TopModulesRowProps {
  topModules: Array<{ module: string; count: number }>;
  maxModuleCount: number;
}

/** 高频操作模块 TOP5。 */
export function TopModulesRow({ topModules, maxModuleCount }: TopModulesRowProps) {
  return (
    <div className="tel-panel flex flex-col gap-2 p-4">
      <header className="flex items-center justify-between gap-3">
        <h2 className="tel-mono flex items-center gap-2 text-sm font-semibold uppercase tracking-[0.08em] text-tel-text">
          高频操作模块
        </h2>
        <span className="tel-label">TOP_MODULES</span>
      </header>
      <div className="flex flex-col gap-1.5">
        {topModules.length === 0 ? (
          <p className="tel-mono py-6 text-center text-xs text-tel-faint">暂无操作模块数据</p>
        ) : (
          topModules.map((m, i) => (
            <div key={m.module} className="flex items-center gap-3">
              <span className="tel-mono w-8 text-right text-xs text-tel-faint">{String(i + 1).padStart(2, "0")}</span>
              <span className="tel-mono w-20 truncate text-xs text-tel-text">{m.module}</span>
              <div className="h-3 flex-1 overflow-hidden rounded-sm bg-white/5">
                <div
                  className="h-full rounded-sm bg-gradient-to-r from-tel-violet/60 to-tel-violet/20"
                  style={{ width: `${Math.max(3, (m.count / maxModuleCount) * 100)}%` }}
                />
              </div>
              <span className="tel-metric w-20 text-right text-sm text-tel-violet">{m.count.toLocaleString("en-US")}</span>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
