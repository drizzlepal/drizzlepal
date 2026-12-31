import { describe, expect, it, vi } from "vitest";
import { render, screen, fireEvent } from "@testing-library/react";
import { GeoChart } from "./geo-chart";
import type { AuditRegionStat } from "@workspace/domains-audit/infrastructure";

const mockRegions: AuditRegionStat[] = [
  { province: "广东省", city: "深圳市", operationCount: 1000, auditCount: 100, uniqueIpCount: 500, errorCount: 10 },
  { province: "北京市", city: "北京市", operationCount: 800, auditCount: 80, uniqueIpCount: 400, errorCount: 5 },
  { province: "浙江省", city: "杭州市", operationCount: 600, auditCount: 60, uniqueIpCount: 300, errorCount: 3 },
  { province: "江苏省", city: "南京市", operationCount: 400, auditCount: 40, uniqueIpCount: 200, errorCount: 2 },
  { province: "四川省", city: "成都市", operationCount: 200, auditCount: 20, uniqueIpCount: 100, errorCount: 1 },
  { province: "湖北省", city: "武汉市", operationCount: 100, auditCount: 10, uniqueIpCount: 50, errorCount: 0 },
];

const mockTopProvinces = [
  { province: "广东省", operationCount: 1000 },
  { province: "北京市", operationCount: 800 },
  { province: "浙江省", operationCount: 600 },
  { province: "江苏省", operationCount: 400 },
  { province: "四川省", operationCount: 200 },
  { province: "湖北省", operationCount: 100 },
];

const mockRegionTotals = {
  operationCount: 3100,
  uniqueIpCount: 1550,
  provinces: 6,
  cities: 6,
};

describe("GeoChart", () => {
  const renderGeoChart = (overrides = {}) => {
    return render(
      <GeoChart
        topProvinces={mockTopProvinces}
        regionTotals={mockRegionTotals}
        maxProvinceCount={1000}
        filteredRegions={mockRegions}
        provinceFilter="all"
        setProvinceFilter={vi.fn()}
        {...overrides}
      />
    );
  };

  it("renders header with title and label", () => {
    renderGeoChart();
    expect(screen.getByText("访客地域分布")).toBeInTheDocument();
    expect(screen.getByText("GEO_DISTRIBUTION")).toBeInTheDocument();
  });

  it("renders GeoRadar with correct data", () => {
    renderGeoChart();
    const radar = screen.getByText("省份 Top6 · 操作量雷达");
    expect(radar).toBeInTheDocument();
  });

  it("renders top provinces horizontal bars", () => {
    renderGeoChart();
    const bars = screen.getAllByText("广东省");
    // Should appear in radar label, horizontal bar, and table
    expect(bars.length).toBeGreaterThanOrEqual(1);
  });

  it("renders province filter chips", () => {
    renderGeoChart();
    expect(screen.getByText("全部")).toBeInTheDocument();
    expect(screen.getByText("广东")).toBeInTheDocument();
    expect(screen.getByText("北京")).toBeInTheDocument();
  });

  it("renders detail table with region data", () => {
    renderGeoChart();
    // Use table cell for province name to be specific (in tbody)
    const tableRows = document.querySelectorAll("tbody tr");
    expect(tableRows.length).toBeGreaterThan(0);
    // Check first row has Guangdong - use textContent without comma in number
    const firstRow = tableRows[0];
    expect(firstRow).toBeDefined();
    expect(firstRow?.textContent).toContain("广东省");
    expect(firstRow?.textContent).toContain("深圳市");
    expect(firstRow?.textContent).toContain("1000");
  });

  it("calls setProvinceFilter when clicking province chip", () => {
    const setProvinceFilter = vi.fn();
    renderGeoChart({ setProvinceFilter });
    fireEvent.click(screen.getByText("广东"));
    expect(setProvinceFilter).toHaveBeenCalledWith("广东省");
  });

  it("renders empty state when no region data", () => {
    render(
      <GeoChart
        topProvinces={[]}
        regionTotals={{ operationCount: 0, uniqueIpCount: 0, provinces: 0, cities: 0 }}
        maxProvinceCount={0}
        filteredRegions={[]}
        provinceFilter="all"
        setProvinceFilter={vi.fn()}
      />
    );
    expect(screen.getByText("当前窗口暂无已解析地域数据（内网采集 IP 不参与解析）")).toBeInTheDocument();
  });

  it("highlights active province filter", () => {
    renderGeoChart({ provinceFilter: "广东省" });
    const guangdongChip = screen.getByRole("button", { name: /广东/ });
    // The active chip has bg-tel-cyan in its class list
    expect(guangdongChip.className).toContain("bg-tel-cyan");
  });
});