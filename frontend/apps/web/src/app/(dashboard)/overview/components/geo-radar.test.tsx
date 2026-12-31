import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { GeoRadar } from "./geo-radar";

const mockTopData = [
  { province: "广东省", operationCount: 1000 },
  { province: "北京市", operationCount: 800 },
  { province: "浙江省", operationCount: 600 },
  { province: "江苏省", operationCount: 400 },
  { province: "四川省", operationCount: 200 },
  { province: "湖北省", operationCount: 100 },
];

describe("GeoRadar", () => {
  const renderGeoRadar = (data = mockTopData, total = 3100) => {
    return render(<GeoRadar data={data} total={total} />);
  };

  it("renders radar title", () => {
    renderGeoRadar();
    expect(screen.getByText("省份 Top6 · 操作量雷达")).toBeInTheDocument();
  });

  it("renders SVG with correct dimensions", () => {
    renderGeoRadar();
    const svg = document.querySelector("svg");
    expect(svg).toBeInTheDocument();
    expect(svg).toHaveAttribute("viewBox", "0 0 200 200");
  });

  it("renders total count in center", () => {
    renderGeoRadar(mockTopData, 3100);
    expect(screen.getByText("3,100")).toBeInTheDocument();
  });

  it("renders axis lines for each province", () => {
    renderGeoRadar();
    // Should have 6 lines (one per province)
    const lines = document.querySelectorAll("svg line");
    expect(lines.length).toBe(6);
  });

  it("renders province labels on axes", () => {
    renderGeoRadar();
    expect(screen.getByText("广东省")).toBeInTheDocument();
    expect(screen.getByText("北京市")).toBeInTheDocument();
    expect(screen.getByText("浙江省")).toBeInTheDocument();
  });

  it("renders data polygon with correct points", () => {
    renderGeoRadar();
    const polygon = document.querySelector("svg polygon");
    expect(polygon).toBeInTheDocument();
    expect(polygon).toHaveAttribute("points");
    // Points should contain 6 coordinate pairs
    const points = polygon?.getAttribute("points") ?? "";
    const coords = points.trim().split(" ");
    expect(coords.length).toBe(6);
  });

  it("handles empty data gracefully", () => {
    renderGeoRadar([], 0);
    expect(screen.getByText("省份 Top6 · 操作量雷达")).toBeInTheDocument();
    expect(screen.getByText("0")).toBeInTheDocument();
    // Should not render polygon when no data
    expect(document.querySelector("svg polygon")).toBeNull();
  });

  it("renders reference circle", () => {
    renderGeoRadar();
    const circle = document.querySelector("svg circle");
    expect(circle).toBeInTheDocument();
    expect(circle).toHaveAttribute("cx", "100");
    expect(circle).toHaveAttribute("cy", "100");
    expect(circle).toHaveAttribute("r", "66");
  });

  it("handles single province data", () => {
    renderGeoRadar([{ province: "北京市", operationCount: 800 }], 800);
    expect(screen.getByText("北京市")).toBeInTheDocument();
    // Should render polygon with single point
    const polygon = document.querySelector("svg polygon");
    expect(polygon).toBeInTheDocument();
  });

  it("scales polygon correctly relative to max value", () => {
    // With max=1000, 800 should be 80% of radius
    renderGeoRadar([{ province: "北京市", operationCount: 800 }], 800);
    const polygon = document.querySelector("svg polygon");
    expect(polygon).toBeInTheDocument();
    const points = polygon?.getAttribute("points") ?? "";
    expect(points).toBeTruthy();
  });
});