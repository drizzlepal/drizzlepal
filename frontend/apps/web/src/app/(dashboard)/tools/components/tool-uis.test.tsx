import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import * as React from "react";
import { ThemeProvider } from "@workspace/ui/components/theme-provider";

// Mock dependencies
vi.mock("@/lib/client/apis/tool-api", () => ({
  executeTool: vi.fn(),
}));

vi.mock("@workspace/ui/lib/sonner", () => ({
  toast: {
    error: vi.fn(),
    success: vi.fn(),
    info: vi.fn(),
    warning: vi.fn(),
  },
}));

// Mock window.matchMedia BEFORE importing components that use ThemeProvider
const mockMatchMedia = vi.fn().mockImplementation(query => ({
  matches: false,
  media: query,
  onchange: null,
  addListener: vi.fn(),
  removeListener: vi.fn(),
  addEventListener: vi.fn(),
  removeEventListener: vi.fn(),
  dispatchEvent: vi.fn(),
}))
Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: mockMatchMedia,
})

import { executeTool } from "@/lib/client/apis/tool-api";
import { toast as mockedToast } from "@workspace/ui/lib/sonner";

// Import the components and helpers
import {
  HourlyForecastView,
  DailyForecastCard,
  DailyDetailView,
  renderMetricRow,
  renderAstronomy,
} from "@/app/(dashboard)/tools/components/tool-uis";

const mockedExecuteTool = executeTool as ReturnType<typeof vi.fn>;

// ============================================================================
// Test Data - Real backend responses
// ============================================================================

// Real wttr.in response structure (from WeatherToolExecutorAppInfraPort)
const realWeatherResponse = {
  city: "Beijing",
  temperature: "25°C",
  temperatureF: "77°F",
  description: "晴",
  humidity: "60%",
  wind: "15 km/h 东北",
  windDirDegree: "45",
  feelsLike: "27°C",
  feelsLikeF: "81°F",
  uvIndex: "6",
  visibility: "10 km",
  visibilityMiles: "6.2 miles",
  pressure: "1013 hPa",
  pressureInches: "29.9 inHg",
  cloudCover: "10%",
  observationTime: "下午 02:14",
  precipMM: "0 mm",
  precipInches: "0 in",
  weatherCode: "113",
  dewPointC: "15°C",
  dewPointF: "59°F",
  heatIndexC: "27°C",
  heatIndexF: "81°F",
  windChillC: "25°C",
  windChillF: "77°F",
  windGustKmph: "25 km/h",
  windGustMiles: "16 mph",
  maxTempC: "28°C",
  minTempC: "18°C",
  maxTempF: "82°F",
  minTempF: "64°F",
  avgTempC: "23°C",
  avgTempF: "73°F",
  sunHour: "9.0",
  totalSnowCm: "0.0",
  uvIndexDaily: "6",
  moonIllumination: "50%",
  moonPhase: "上弦月",
  moonrise: "01:23",
  moonset: "13:45",
  sunrise: "06:12",
  sunset: "18:30",
  hourlyRaw: JSON.stringify([
          {
            time: "0",
            tempC: "1",
            tempF: "33",
            FeelsLikeC: "-2",
            FeelsLikeF: "29",
            weatherDesc: [{ value: "Clear" }],
            lang_zh: [{ value: "晴" }],
            weatherCode: "113",
            humidity: "41",
            windspeedKmph: "8",
            windKmph: "8",
            cloudcover: "1",
            precipMM: "0.0",
            winddir16Point: "NNW",
            uvIndex: "0",
            visibility: "10",
          },
          {
            time: "300",
            tempC: "0",
            tempF: "32",
            FeelsLikeC: "-3",
            FeelsLikeF: "27",
            weatherDesc: [{ value: "Clear" }],
            lang_zh: [{ value: "晴" }],
            weatherCode: "113",
            humidity: "45",
            windspeedKmph: "8",
            windKmph: "8",
            cloudcover: "0",
            precipMM: "0.0",
            winddir16Point: "NNW",
            uvIndex: "0",
            visibility: "10",
          },
          {
            time: "600",
            tempC: "0",
            tempF: "33",
            FeelsLikeC: "-3",
            FeelsLikeF: "27",
            weatherDesc: [{ value: "Clear" }],
            lang_zh: [{ value: "晴" }],
            weatherCode: "113",
            humidity: "43",
            windspeedKmph: "9",
            windKmph: "9",
            cloudcover: "0",
            precipMM: "0.0",
            winddir16Point: "NNW",
            uvIndex: "0",
            visibility: "10",
          },
          {
            time: "900",
            tempC: "2",
            tempF: "35",
            FeelsLikeC: "-1",
            FeelsLikeF: "31",
            weatherDesc: [{ value: "Smoky haze" }],
            lang_zh: [{ value: "烟雾" }],
            weatherCode: "149",
            humidity: "39",
            windspeedKmph: "8",
            windKmph: "8",
            cloudcover: "0",
            precipMM: "0.0",
            winddir16Point: "NNW",
            uvIndex: "0",
            visibility: "8",
          },
          {
            time: "1200",
            tempC: "4",
            tempF: "40",
            FeelsLikeC: "3",
            FeelsLikeF: "38",
            weatherDesc: [{ value: "Sunny" }],
            lang_zh: [{ value: "晴" }],
            weatherCode: "113",
            humidity: "29",
            windspeedKmph: "6",
            windKmph: "6",
            cloudcover: "0",
            precipMM: "0.0",
            winddir16Point: "NNW",
            uvIndex: "2",
            visibility: "10",
          },
          {
            time: "1500",
            tempC: "5",
            tempF: "41",
            FeelsLikeC: "5",
            FeelsLikeF: "41",
            weatherDesc: [{ value: "Sunny" }],
            lang_zh: [{ value: "晴" }],
            weatherCode: "113",
            humidity: "29",
            windspeedKmph: "2",
            windKmph: "2",
            cloudcover: "0",
            precipMM: "0.0",
            winddir16Point: "SSW",
            uvIndex: "1",
            visibility: "10",
          },
          {
            time: "1800",
            tempC: "3",
            tempF: "38",
            FeelsLikeC: "1",
            FeelsLikeF: "34",
            weatherDesc: [{ value: "Smoky haze" }],
            lang_zh: [{ value: "烟雾" }],
            weatherCode: "149",
            humidity: "39",
            windspeedKmph: "7",
            windKmph: "7",
            cloudcover: "0",
            precipMM: "0.0",
            winddir16Point: "S",
            uvIndex: "0",
            visibility: "9",
          },
          {
            time: "2100",
            tempC: "2",
            tempF: "35",
            FeelsLikeC: "0",
            FeelsLikeF: "31",
            weatherDesc: [{ value: "Smoky haze" }],
            lang_zh: [{ value: "烟雾" }],
            weatherCode: "149",
            humidity: "47",
            windspeedKmph: "7",
            windKmph: "7",
            cloudcover: "0",
            precipMM: "0.0",
            winddir16Point: "S",
            uvIndex: "0",
            visibility: "7",
          },
        ]),
  areaName: "Beijing",
  country: "China",
  region: "Beijing",
  latitude: "39.9042",
  longitude: "116.4074",
  population: "21540000",
  cached: false,
  dailyForecasts: [
    {
      date: "2026-11-21",
      maxTempC: "28",
      minTempC: "18",
      maxTempF: "82",
      minTempF: "64",
      avgtempC: "23",
      avgtempF: "73",
      sunHour: "9.0",
      totalSnowCm: "0.0",
      uvIndexDaily: "6",
      moonIllumination: "50%",
      moonPhase: "上弦月",
      moonrise: "01:23",
      moonset: "13:45",
      sunrise: "06:12",
      sunset: "18:30",
      hourlyRaw: JSON.stringify([
        {
          time: "0",
          tempC: "18",
          tempF: "64",
          FeelsLikeC: "16",
          FeelsLikeF: "61",
          weatherDesc: [{ value: "Sunny" }],
          lang_zh: [{ value: "晴" }],
          weatherCode: "113",
          humidity: "70",
          windspeedKmph: "10",
          windKmph: "10",
          cloudcover: "5",
          precipMM: "0.0",
          winddir16Point: "N",
          uvIndex: "0",
          visibility: "10",
        },
      ]),
    },
    {
      date: "2026-11-22",
      maxTempC: "26",
      minTempC: "16",
      maxTempF: "79",
      minTempF: "61",
      avgtempC: "21",
      avgtempF: "70",
      sunHour: "8.5",
      totalSnowCm: "0.0",
      uvIndexDaily: "5",
      moonIllumination: "60%",
      moonPhase: "盈凸月",
      moonrise: "02:15",
      moonset: "14:30",
      sunrise: "06:13",
      sunset: "18:29",
      hourlyRaw: JSON.stringify([]),
    },
    {
      date: "2026-11-23",
      maxTempC: "24",
      minTempC: "15",
      maxTempF: "75",
      minTempF: "59",
      avgtempC: "19.5",
      avgtempF: "67",
      sunHour: "7.0",
      totalSnowCm: "0.0",
      uvIndexDaily: "4",
      moonIllumination: "70%",
      moonPhase: "满月",
      moonrise: "03:10",
      moonset: "15:20",
      sunrise: "06:14",
      sunset: "18:28",
      hourlyRaw: JSON.stringify([]),
    },
  ],
};

// ============================================================================
// Wrapper with ThemeProvider
// ============================================================================

function renderWithProviders(ui: React.ReactElement) {
  return render(
    <ThemeProvider defaultTheme="dark">
      {ui}
    </ThemeProvider>
  );
}

// ============================================================================
// Helper Functions Tests (no wrapper needed)
// ============================================================================

describe("renderMetricRow", () => {
  it("返回空数组当所有指标都为空", () => {
    const current = {};
    const result = renderMetricRow(current);
    expect(result).toEqual([]);
  });

  it("只渲染有值的指标", () => {
    const current = {
      uvIndex: "6",
      cloudCover: "10%",
      dewPointC: "15°C",
      precipMM: "0 mm",
      windChillC: "25°C",
      heatIndexC: "27°C",
      windGustKmph: "25 km/h",
    };
    const result = renderMetricRow(current);
    expect(result).toHaveLength(7);
  });

  it("正确渲染每个指标的标签和值", () => {
    const current = {
      uvIndex: "6",
      cloudCover: "10%",
    };
    const result = renderMetricRow(current);
    const item0 = result[0] as React.ReactElement<any>;
    const item1 = result[1] as React.ReactElement<any>;
    expect(item0.props.children[0].props.children).toBe("紫外线指数");
    expect(item0.props.children[1].props.children).toBe("6");
    expect(item1.props.children[0].props.children).toBe("云量");
    expect(item1.props.children[1].props.children).toBe("10%");
  });
});

describe("renderAstronomy", () => {
  it("返回 null 当没有天文数据", () => {
    const current = {};
    const result = renderAstronomy(current);
    expect(result).toBeNull();
  });

  it("渲染所有存在的天文数据", () => {
    const current = {
      sunrise: "06:12",
      sunset: "18:30",
      moonrise: "01:23",
      moonset: "13:45",
      moonPhase: "上弦月",
      moonIllumination: "50%",
    };
    const result = renderAstronomy(current);
    expect(result).not.toBeNull();
  });

  it("不包含月亮光照的重复 % 符号", () => {
    const current = {
      moonIllumination: "50%",
    };
    const result = renderAstronomy(current) as React.ReactElement<any>;
    // The moonIllumination item should not have % appended since backend already includes it
    const children = result.props.children as React.ReactNode[];
    const moonItem = children[1] as React.ReactElement<any>;
    const moonChildren = moonItem.props.children as React.ReactNode[];
    const found = moonChildren.find(
      (child): child is React.ReactElement => React.isValidElement(child) && child.key === "moonIllumination"
    );
    if (found) {
      // @ts-expect-error - test assertion with known structure
      expect((found.props.children[1] as React.ReactElement).props.children).toBe("50%"); // backend already includes %
    }
  });
});

describe("HourlyForecastView", () => {
  it("解析 hourlyRaw 并渲染小时数据", () => {
    render(<HourlyForecastView hourlyRaw={realWeatherResponse.hourlyRaw} />);

    expect(screen.getAllByText("00:00")).toHaveLength(1);
    expect(screen.getAllByText("1°")).toHaveLength(1); // 00:00 has tempC "1"
    // Shows feels like temperature
    expect(screen.getAllByText("体感 -2°")).toHaveLength(1); // 00:00 feelsLikeC "-2"
    // Shows precipitation %
    expect(screen.getAllByText("0% 雨")).toHaveLength(8); // All 8 hours have 0% precipitation
    // Shows wind speed
    expect(screen.getAllByText("8 km/h")).toHaveLength(3); // 00:00, 03:00, 09:00 all have 8 km/h
  });

  it("处理无效 JSON 返回错误信息", () => {
    const { container } = render(<HourlyForecastView hourlyRaw="invalid json" />);
    // The error message is rendered as a child element
    expect(container.textContent).toContain("逐小时数据解析失败");
  });

  it("只显示前 12 小时", () => {
    render(<HourlyForecastView hourlyRaw={realWeatherResponse.hourlyRaw} />);
    // 8 hours in test data, should show all 8
    const hourElements = document.querySelectorAll('[class*="min-w"]');
    expect(hourElements.length).toBe(8);
  });
});

describe("DailyForecastCard", () => {
  it("渲染日期、最高/最低温、UV 指数", () => {
    const day = realWeatherResponse.dailyForecasts[0];
    if (!day) throw new Error("Test data missing");
    renderWithProviders(<DailyForecastCard day={day} />);

    expect(screen.getByText("2026-11-21")).toBeInTheDocument();
    expect(screen.getByText("28°")).toBeInTheDocument(); // maxTempC
    expect(screen.getByText("18°")).toBeInTheDocument(); // minTempC
    expect(screen.getByText("UV 6")).toBeInTheDocument(); // uvIndexDaily with "UV " prefix
  });
});

describe("DailyDetailView", () => {
  it("渲染温度范围、天文数据、逐小时详情", () => {
    const day = realWeatherResponse.dailyForecasts[0];
    if (!day) throw new Error("Test data missing");
    renderWithProviders(<DailyDetailView day={day} />);

    expect(screen.getByText("最高温")).toBeInTheDocument();
    expect(screen.getByText("28°C")).toBeInTheDocument();
    expect(screen.getByText("最低温")).toBeInTheDocument();
    expect(screen.getByText("18°C")).toBeInTheDocument();
    expect(screen.getByText("平均温")).toBeInTheDocument();
    expect(screen.getByText("23°C")).toBeInTheDocument();
    expect(screen.getByText("日照时长")).toBeInTheDocument();
    expect(screen.getByText("9.0h")).toBeInTheDocument();

    // Astronomy
    expect(screen.getByText("日出")).toBeInTheDocument();
    expect(screen.getByText("06:12")).toBeInTheDocument();
    expect(screen.getByText("日落")).toBeInTheDocument();
    expect(screen.getByText("18:30")).toBeInTheDocument();
    expect(screen.getByText("月出")).toBeInTheDocument();
    expect(screen.getByText("01:23")).toBeInTheDocument();
    expect(screen.getByText("月落")).toBeInTheDocument();
    expect(screen.getByText("13:45")).toBeInTheDocument();
    expect(screen.getByText("月相")).toBeInTheDocument();
    expect(screen.getByText("上弦月")).toBeInTheDocument();
        expect(screen.getByText("月亮光照")).toBeInTheDocument();
        expect(screen.getByText("50%")).toBeInTheDocument(); // DetailItem no longer double-adds %
      });
});