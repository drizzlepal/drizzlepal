"use client";

import { useEffect, useState } from "react";
import { Sun, Cloud, CloudRain, CloudSnow, CloudLightning, Wind, Droplets, Thermometer } from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";

interface WeatherData {
  city: string;
  temperature: string;
  description: string;
  humidity: string;
  wind: string;
  feelsLike: string;
  uvIndex: string;
  visibility: string;
  pressure: string;
  cloudCover: string;
  observationTime: string;
  areaName?: string;
  country?: string;
  region?: string;
  error?: string;
}

interface WeatherWidgetProps {
  /** 默认城市，可通过 URL 参数覆盖 */
  defaultCity?: string;
}

/** 天气图标映射 */
function getWeatherIcon(description: string) {
  const desc = description.toLowerCase();
  if (desc.includes("雨") || desc.includes("rain") || desc.includes("drizzle")) return <CloudRain className="w-8 h-8 text-blue-500" />;
  if (desc.includes("雪") || desc.includes("snow")) return <CloudSnow className="w-8 h-8 text-blue-300" />;
  if (desc.includes("雷") || desc.includes("thunder")) return <CloudLightning className="w-8 h-8 text-yellow-500" />;
  if (desc.includes("云") || desc.includes("阴") || desc.includes("cloud") || desc.includes("overcast")) return <Cloud className="w-8 h-8 text-gray-400" />;
  if (desc.includes("雾") || desc.includes("霾") || desc.includes("fog") || desc.includes("haze") || desc.includes("smog")) return <Cloud className="w-8 h-8 text-gray-500" />;
  return <Sun className="w-8 h-8 text-yellow-500" />;
}

export function WeatherWidget({ defaultCity = "北京" }: WeatherWidgetProps) {
  const [weather, setWeather] = useState<WeatherData | null>(null);
  const [loading, setLoading] = useState(true);
  const [city, setCity] = useState(defaultCity);

  useEffect(() => {
    const fetchWeather = async () => {
      setLoading(true);
      try {
        // 通过工具执行接口获取天气
        const res = await fetch("/api/tools/execute", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ code: "weather", params: { city } }),
        });
        const data = await res.json();
        if (data.result) {
          setWeather(data.result);
        } else {
          setWeather({ 
            city, 
            temperature: "N/A",
            description: "获取失败",
            humidity: "N/A",
            wind: "N/A",
            feelsLike: "N/A",
            uvIndex: "N/A",
            visibility: "N/A",
            pressure: "N/A",
            cloudCover: "N/A",
            observationTime: "N/A",
            error: data.message || "获取天气失败"
          });
        }
      } catch {
        setWeather({ 
          city, 
          temperature: "N/A",
          description: "网络错误",
          humidity: "N/A",
          wind: "N/A",
          feelsLike: "N/A",
          uvIndex: "N/A",
          visibility: "N/A",
          pressure: "N/A",
          cloudCover: "N/A",
          observationTime: "N/A",
          error: "网络错误，无法获取天气" 
        });
      } finally {
        setLoading(false);
      }
    };
    fetchWeather();
  }, [city]);

  // 解析城市名（去除错误信息）
  const displayCity = weather?.city || city;

  if (loading) {
    return (
      <div className="rounded-2xl border border-border/60 bg-muted/50 p-4 animate-pulse">
        <div className="flex items-center gap-3">
          <div className="h-10 w-10 rounded-full bg-muted/60" />
          <div className="flex-1 space-y-2">
            <div className="h-4 w-24 rounded bg-muted/60" />
            <div className="h-3 w-16 rounded bg-muted/60" />
          </div>
        </div>
      </div>
    );
  }

  if (weather?.error) {
    return (
      <div className="rounded-2xl border border-border/60 bg-muted/50 p-4">
        <div className="flex items-center gap-3 text-muted-foreground">
          <Cloud className="w-5 h-5" />
          <span>{weather.error}</span>
        </div>
      </div>
    );
  }

  if (!weather) {
    return null;
  }

  const icon = getWeatherIcon(weather.description);

  return (
    <section
      aria-label="天气卡片"
      className="relative overflow-hidden rounded-2xl border border-border/60 bg-gradient-to-br from-muted/50 to-muted/30 p-4 shadow-xl shadow-black/10 backdrop-blur-sm"
    >
      {/* 顶部装饰 */}
      <div aria-hidden className="pointer-events-none absolute -right-4 -top-4 size-24 rounded-full bg-primary/10 blur-2xl" />
      <div aria-hidden className="pointer-events-none absolute -bottom-3 -left-3 size-20 rounded-full bg-secondary/10 blur-2xl" />

      {/* 头部：城市名 + 图标 */}
      <div className="relative flex items-center justify-between mb-3">
        <div className="flex items-center gap-2">
          <span className="relative flex size-8 items-center justify-center rounded-lg border border-primary/40 bg-primary/10 text-primary">
            {icon}
          </span>
          <div>
            <h3 className="text-sm font-semibold tracking-[-0.015em] text-foreground">
              {weather.areaName || weather.city}
              {weather.region && <span className="ml-1.5 text-[0.6875rem] font-normal text-muted-foreground">{weather.region}</span>}
            </h3>
            <p className="text-[0.625rem] text-muted-foreground">{weather.country} · 更新于 {weather.observationTime}</p>
          </div>
        </div>
      </div>

      {/* 核心天气信息 */}
      <div className="relative flex items-center justify-between mb-4">
        <div className="flex flex-col items-start gap-1">
          <p className="text-4xl font-bold tracking-tight text-foreground">{weather.temperature}</p>
          <p className="text-sm font-medium text-primary">{weather.description}</p>
          <p className="text-[0.6875rem] text-muted-foreground">体感 {weather.feelsLike}</p>
        </div>
        <div className="text-right hidden sm:block">
          <p className="text-xl font-semibold text-foreground">{weather.temperature}</p>
          <p className="text-[0.6875rem] text-muted-foreground">最高/最低</p>
        </div>
      </div>

      {/* 详细指标网格 */}
      <div className="grid grid-cols-2 gap-3 text-sm">
        <div className="flex items-center gap-2 rounded-xl border border-border/60 bg-muted/50 px-3 py-2.5">
          <Droplets className="w-4 h-4 text-blue-500" />
          <div>
            <p className="text-[0.625rem] text-muted-foreground">湿度</p>
            <p className="font-medium text-foreground">{weather.humidity}</p>
          </div>
        </div>
        <div className="flex items-center gap-2 rounded-xl border border-border/60 bg-muted/50 px-3 py-2.5">
          <Wind className="w-4 h-4 text-green-500" />
          <div>
            <p className="text-[0.625rem] text-muted-foreground">风力</p>
            <p className="font-medium text-foreground">{weather.wind}</p>
          </div>
        </div>
        <div className="flex items-center gap-2 rounded-xl border border-border/60 bg-muted/50 px-3 py-2.5">
          <Thermometer className="w-4 h-4 text-orange-500" />
          <div>
            <p className="text-[0.625rem] text-muted-foreground">体感</p>
            <p className="font-medium text-foreground">{weather.feelsLike}</p>
          </div>
        </div>
        <div className="flex items-center gap-2 rounded-xl border border-border/60 bg-muted/50 px-3 py-2.5">
          <Sun className="w-4 h-4 text-yellow-500" />
          <div>
            <p className="text-[0.625rem] text-muted-foreground">紫外线</p>
            <p className="font-medium text-foreground">{weather.uvIndex}</p>
          </div>
        </div>
        <div className="flex items-center gap-2 rounded-xl border border-border/60 bg-muted/50 px-3 py-2.5">
          <Cloud className="w-4 h-4 text-gray-500" />
          <div>
            <p className="text-[0.625rem] text-muted-foreground">能见度</p>
            <p className="font-medium text-foreground">{weather.visibility}</p>
          </div>
        </div>
        <div className="flex items-center gap-2 rounded-xl border border-border/60 bg-muted/50 px-3 py-2.5">
          <Cloud className="w-4 h-4 text-gray-500" />
          <div>
            <p className="text-[0.625rem] text-muted-foreground">气压</p>
            <p className="font-medium text-foreground">{weather.pressure}</p>
          </div>
        </div>
        <div className="flex items-center gap-2 rounded-xl border border-border/60 bg-muted/50 px-3 py-2.5">
          <Cloud className="w-4 h-4 text-gray-500" />
          <div>
            <p className="text-[0.625rem] text-muted-foreground">云量</p>
            <p className="font-medium text-foreground">{weather.cloudCover}</p>
          </div>
        </div>
      </div>
    </section>
  );
}

/** 天气图标映射 */
