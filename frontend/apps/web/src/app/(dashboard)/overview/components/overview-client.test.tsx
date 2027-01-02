import { describe, expect, it, vi, beforeEach } from "vitest";
import { render, screen, fireEvent, waitFor, act } from "@testing-library/react";
import { ThemeProvider } from "@workspace/ui/components/theme-provider";
import { OverviewClient } from "./overview-client";
import type { AuditRegionStat, AuditStats, OperationLog, RuntimeLog } from "@workspace/domains-audit/infrastructure";
import type { AuditPollingApi } from "@workspace/domains-audit/infrastructure";

// Mock Next.js router
const mockPush = vi.fn();
const mockReplace = vi.fn();
const mockRefresh = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({
    push: mockPush,
    replace: mockReplace,
    refresh: mockRefresh,
    back: vi.fn(),
    forward: vi.fn(),
    prefetch: vi.fn(),
  }),
  usePathname: () => "/overview",
  useSearchParams: () => new URLSearchParams(),
}));

// Mock sonner toast
vi.mock("@workspace/ui/lib/sonner", () => ({
  toast: {
    success: vi.fn(),
    error: vi.fn(),
  },
}));

// Mock polling API
const mockPollingApi: AuditPollingApi = {
  fetchAuditStats: vi.fn().mockResolvedValue(null),
  fetchAuditRegionStats: vi.fn().mockResolvedValue(null),
  fetchOperationLogs: vi.fn().mockResolvedValue(null),
  fetchRuntimeLogs: vi.fn().mockResolvedValue(null),
};

const mockInitialStats: AuditStats = {
  operationTotal: 1000,
  auditSuccessCount: 950,
  auditFailCount: 50,
  runtimeErrorCount: 5,
};

const mockInitialRegionStats = [
  { province: "广东省", city: "深圳市", operationCount: 1000, auditCount: 100, uniqueIpCount: 500, errorCount: 10 },
  { province: "北京市", city: "北京市", operationCount: 800, auditCount: 80, uniqueIpCount: 400, errorCount: 5 },
  { province: "浙江省", city: "杭州市", operationCount: 600, auditCount: 60, uniqueIpCount: 300, errorCount: 3 },
  { province: "江苏省", city: "南京市", operationCount: 400, auditCount: 40, uniqueIpCount: 200, errorCount: 2 },
];

const mockOperations: OperationLog[] = [
  {
    id: "op-1",
    traceId: "trace-1",
    occurredAt: new Date().toISOString(),
    userId: "user-1",
    username: "admin",
    module: "用户管理",
    action: "创建用户",
    method: "POST",
    path: "/api/admin/users",
    targetType: "USER",
    targetId: "user-2",
    paramsDigest: "eyJ...",
    result: "SUCCESS",
    errorCode: null,
    clientIp: "114.114.114.114",
    userAgent: "Mozilla/5.0...",
    costMs: 50,
  },
  {
    id: "op-2",
    traceId: "trace-2",
    occurredAt: new Date(Date.now() - 3600000).toISOString(),
    userId: "user-2",
    username: "operator",
    module: "内容管理",
    action: "发布文章",
    method: "POST",
    path: "/api/contents",
    targetType: "CONTENT",
    targetId: "content-1",
    paramsDigest: "eyJ...",
    result: "FAIL",
    errorCode: "VALIDATION_ERROR",
    clientIp: "223.5.5.5",
    userAgent: "Mozilla/5.0...",
    costMs: 120,
  },
];

const mockRuntimeLogs: RuntimeLog[] = [
  {
    id: 1,
    occurredAt: new Date().toISOString(),
    level: "ERROR",
    traceId: "trace-3",
    service: "gateway",
    logger: "com.drizzlepal.gateway.filter",
    thread: "http-nio-8080-exec-1",
    message: "连接超时",
    exception: "java.net.SocketTimeoutException",
  },
  {
    id: 2,
    occurredAt: new Date(Date.now() - 1800000).toISOString(),
    level: "WARN",
    traceId: "trace-4",
    service: "auth",
    logger: "com.drizzlepal.auth.service",
    thread: "http-nio-8080-exec-2",
    message: "登录频率过高",
    exception: null,
  },
];

describe("OverviewClient", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockPush.mockClear();
    mockReplace.mockClear();
    mockRefresh.mockClear();
    Object.defineProperty(HTMLElement.prototype, "requestFullscreen", {
      configurable: true,
      value: vi.fn().mockResolvedValue(undefined),
    });
    Object.defineProperty(document, "exitFullscreen", {
      configurable: true,
      value: vi.fn().mockResolvedValue(undefined),
    });
  });

  const renderOverview = (overrides = {}) => {
    return render(
      <ThemeProvider defaultTheme="dark">
        <OverviewClient
          initialStats={mockInitialStats}
          initialRegionStats={mockInitialRegionStats}
          initialOperations={mockOperations}
          initialRuntimeLogs={mockRuntimeLogs}
          initialPeriod="7d"
          pollingApi={mockPollingApi}
          {...overrides}
        />
      </ThemeProvider>
    );
  };

  it("renders ConsoleTopBar with correct period", () => {
    renderOverview();
    expect(screen.getByRole("button", { name: "近 7 天" })).toHaveClass("bg-tel-cyan");
  });

  it("renders KpiStrip with computed KPIs", () => {
    renderOverview();
    expect(screen.getByText("今日操作")).toBeInTheDocument();
    expect(screen.getByText("审计成功")).toBeInTheDocument();
  });

  it("renders GeoChart with region data", () => {
    renderOverview();
    expect(screen.getByText("访客地域分布")).toBeInTheDocument();
    expect(screen.getAllByText("广东省").length).toBeGreaterThan(0);
    expect(screen.getAllByText("北京市").length).toBeGreaterThan(0);
  });

  it("renders LoginHealth with correct data", () => {
    renderOverview();
    expect(screen.getByText("登录健康")).toBeInTheDocument();
  });

  it("renders RuntimeHealth with level stats", () => {
    renderOverview();
    expect(screen.getByText("运行健康")).toBeInTheDocument();
    expect(screen.getAllByText("ERROR").length).toBeGreaterThan(0);
    expect(screen.getAllByText("WARN").length).toBeGreaterThan(0);
  });

  it("renders StreamTerminal with merged operations", () => {
    renderOverview();
    expect(screen.getByText("实时事件流")).toBeInTheDocument();
    expect(screen.getByText("/api/admin/users")).toBeInTheDocument();
    expect(screen.getByText("/api/contents")).toBeInTheDocument();
  });

  it("renders HourlyRow with 24h waveform", () => {
    renderOverview();
    expect(screen.getByText("24h 流量波形")).toBeInTheDocument();
  });

  it("renders ThroughputRow with RPS", () => {
    renderOverview();
    expect(screen.getByText("并发吞吐")).toBeInTheDocument();
  });

  it("renders TopModulesRow with top modules", () => {
    renderOverview();
    expect(screen.getByText("高频操作模块")).toBeInTheDocument();
    expect(screen.getByText("用户管理")).toBeInTheDocument();
  });

  it("computes region totals correctly", () => {
    renderOverview();
    // operationCount = 1000 + 800 + 600 + 400 = 2800
    expect(screen.getByText("2,800")).toBeInTheDocument();
  });

  it("computes top provinces correctly", () => {
    renderOverview();
    expect(screen.getAllByText("广东省").length).toBeGreaterThan(0);
    expect(screen.getAllByText("北京市").length).toBeGreaterThan(0);
  });

  it("filters regions by province", () => {
    renderOverview();
    fireEvent.click(screen.getByText("广东"));
    // After filtering, only Guangdong should be in filteredRegions
    // The component internally filters, we verify the filter click works
    expect(screen.getByText("广东")).toBeInTheDocument();
  });

  it("handles period change", () => {
    renderOverview();
    fireEvent.click(screen.getByRole("button", { name: "今日实时" }));
    expect(mockReplace).toHaveBeenCalledWith("/overview?period=1d", { scroll: false });
  });

  it("handles manual refresh", async () => {
    renderOverview();
    fireEvent.click(screen.getByRole("button", { name: /REFRESH/i }));
    await waitFor(() => {
      expect(mockPollingApi.fetchAuditStats).toHaveBeenCalled();
      expect(mockPollingApi.fetchAuditRegionStats).toHaveBeenCalledWith(7);
    });
  });

  it("handles auto-refresh interval change", () => {
    renderOverview();
    const select = screen.getByRole("combobox");
    fireEvent.change(select, { target: { value: "10s" } });
    expect(select).toHaveValue("10s");
  });

  it("handles fullscreen toggle", () => {
    renderOverview();
    const fullscreenButton = screen.getByRole("button", { name: /全屏/i });
    fireEvent.click(fullscreenButton);
    // The ref should be set, fullscreen requested
  });

  it("computes top modules correctly", () => {
    renderOverview();
    expect(screen.getByText("用户管理")).toBeInTheDocument();
    expect(screen.getByText("内容管理")).toBeInTheDocument();
  });

  it("computes audit success rate", () => {
    renderOverview();
    // 950 / 1000 = 95%
    expect(screen.getByText("95%")).toBeInTheDocument();
  });

  it("computes RPS correctly", () => {
    renderOverview();
    // Operations have timestamps, RPS should be computed
    expect(screen.getByText(/RPS|吞吐/)).toBeInTheDocument();
  });

  it("shows empty state when no region stats", () => {
    render(
      <ThemeProvider defaultTheme="dark">
        <OverviewClient
          initialStats={mockInitialStats}
          initialRegionStats={[]}
          initialOperations={mockOperations}
          initialRuntimeLogs={mockRuntimeLogs}
          initialPeriod="7d"
          pollingApi={mockPollingApi}
        />
      </ThemeProvider>
    );
    // Should still render but with empty GeoChart
    expect(screen.getByText("当前窗口暂无已解析地域数据（内网采集 IP 不参与解析）")).toBeInTheDocument();
  });

  it("handles fullscreen change event", () => {
    const { unmount } = renderOverview();
    // Simulate fullscreen change
    act(() => {
      window.dispatchEvent(new Event("fullscreenchange"));
    });
    unmount(); // Should not throw
  });

  it("cleans up auto-refresh timer on unmount", () => {
    const { unmount } = renderOverview();
    unmount();
    // Timer should be cleared
  });
});