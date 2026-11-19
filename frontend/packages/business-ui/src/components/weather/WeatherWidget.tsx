"use client";

import { useEffect, useState, useRef, useCallback } from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogDescription,
} from "@workspace/ui/components/dialog";
import {
  WeatherHeader,
  WeatherCurrent,
  WeatherMetrics,
  WeatherAstronomy,
  WeatherDeepMetrics,
  WeatherHourlyForecastSection,
  WeatherDailyTrendSection,
} from "../index";
import {
  Icons,
  getWeatherIcon,
  parseHourlyForecast,
} from ".";

interface WeatherData {
  city: string;
  temperature: string;
  temperatureF: string;
  description: string;
  humidity: string;
  wind: string;
  feelsLike: string;
  feelsLikeF: string;
  uvIndex: string;
  visibility: string;
  visibilityMiles: string;
  pressure: string;
  pressureInches: string;
  cloudCover: string;
  observationTime: string;
  precipMM: string;
  precipInches: string;
  weatherCode: string;
  windDirDegree?: string;
  areaName?: string;
  country?: string;
  region?: string;
  maxTempC?: string;
  minTempC?: string;
  maxTempF?: string;
  minTempF?: string;
  avgTempC?: string;
  avgTempF?: string;
  sunHour?: string;
  totalSnowCm?: string;
  uvIndexDaily?: string;
  moonIllumination?: string;
  moonPhase?: string;
  moonrise?: string;
  moonset?: string;
  sunrise?: string;
  sunset?: string;
  latitude?: string;
  longitude?: string;
  population?: string;
  hourlyRaw?: string;
  dailyForecasts?: Array<{
    date: string;
    maxTempC: string;
    minTempC: string;
    maxTempF: string;
    minTempF: string;
    avgtempC: string;
    avgtempF: string;
    sunHour: string;
    totalSnowCm: string;
    uvIndexDaily: string;
    moonIllumination: string;
    moonPhase: string;
    moonrise: string;
    moonset: string;
    sunrise: string;
    sunset: string;
    hourlyRaw: string;
  }>;
  error?: string;
  cached?: boolean;
}

interface HourlyForecast {
  time: string;
  tempC: string;
  tempF: string;
  feelsLikeC: string;
  feelsLikeF: string;
  weatherDesc: string;
  weatherCode: string;
  precipMM: string;
  humidity: string;
  windKmph: string;
  windDir: string;
  uvIndex: string;
  visibility: string;
  cloudCover: string;
}

interface WeatherWidgetProps {
  defaultCity?: string;
  className?: string;
}

export function WeatherWidget({ defaultCity = "北京", className }: WeatherWidgetProps) {
  const [weather, setWeather] = useState<WeatherData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [hourlyForecast, setHourlyForecast] = useState<HourlyForecast[]>([]);
  const hourlyContainerRef = useRef<HTMLDivElement | null>(null);

  const toggleDialog = useCallback(() => {
    const n = !dialogOpen;
    setDialogOpen(n);
    localStorage.setItem("weather-widget-expanded", String(n));
  }, [dialogOpen]);

  useEffect(() => {
    const fetchWeather = async () => {
      setLoading(true);
      setError(null);
      try {
        let city = defaultCity;
        try {
          const ipRes = await fetch("/api/tools/execute", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ code: "ip-location", params: { ip: "current" } }),
          });
          const ipData = await ipRes.json();
          if (ipData.result?.found && ipData.result?.city) city = ipData.result.city;
          else if (ipData.result?.found && ipData.result?.regionName) city = ipData.result.regionName;
        } catch {
          console.warn("IP location failed, using default city:", defaultCity);
        }
        const weatherRes = await fetch("/api/tools/execute", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ code: "weather", params: { city } }),
        });
        const weatherData = await weatherRes.json();
        if (weatherData.result) {
          setWeather(weatherData.result);
          if (weatherData.result.hourlyRaw) {
            setHourlyForecast(parseHourlyForecast(weatherData.result.hourlyRaw));
          }
        } else {
          setError(weatherData.message || "获取天气失败");
        }
      } catch {
        setError("网络错误，无法获取天气");
      } finally {
        setLoading(false);
      }
    };
    fetchWeather();
  }, [defaultCity]);

  if (loading) {
    return (
      <section
        aria-label="天气卡片"
        className={cn(
          "w-full max-w-[440px] rounded-2xl border border-border/60 bg-card/95 backdrop-blur-2xl shadow-2xl overflow-hidden animate-pulse",
          className
        )}
      >
        <div className="absolute top-0 inset-x-0 h-36 bg-gradient-to-b from-primary/15 via-primary/5 to-transparent pointer-events-none" />
        <div className="relative z-10 p-4 space-y-4">
          <div className="h-8 bg-muted/50 rounded-full w-1/3" />
          <div className="h-12 bg-muted/50 rounded-full w-1/2" />
          <div className="grid grid-cols-4 gap-2">
            {[1, 2, 3, 4].map((i) => (
              <div key={i} className="h-16 bg-muted/50 rounded-lg" />
            ))}
          </div>
        </div>
      </section>
    );
  }

  if (error) {
    return (
      <section
        aria-label="天气卡片"
        className={cn(
          "w-full max-w-[440px] rounded-2xl border border-border/60 bg-card/95 backdrop-blur-2xl shadow-2xl overflow-hidden p-4",
          className
        )}
      >
        <div className="flex items-center gap-3 text-muted-foreground justify-center py-8">
          <span className="w-7 h-7 text-muted-foreground">{Icons.cloud_off}</span>
          <span>{error}</span>
          <button onClick={() => window.location.reload()} className="ml-auto text-xs text-primary hover:underline">
            重试
          </button>
        </div>
      </section>
    );
  }

  if (!weather) return null;

  const displayCity = weather.areaName || weather.region || weather.city;
  const country = weather.country || "";
  const region = weather.region || "";
  const translatedDesc = weather.description;
  const mainIcon = getWeatherIcon(translatedDesc);

  return (
    <div className={cn("w-full max-w-[440px]", className)}>
      <section
        aria-label="天气卡片"
        className={cn(
          "w-full max-w-[440px] flex flex-col rounded-2xl border border-border/60 bg-muted/60 p-4 sm:backdrop-blur-md overflow-hidden transition-all duration-300",
          "hover:border-border/80"
        )}
      >
        {/* 玻璃面板环境辉光 */}
        <div aria-hidden className="pointer-events-none absolute -right-10 -top-10 hidden size-36 rounded-full bg-primary/10 blur-2xl sm:block" />
        <div aria-hidden className="pointer-events-none absolute -bottom-8 -left-8 hidden size-28 rounded-full bg-secondary/10 blur-2xl sm:block" />

        <WeatherHeader
          city={displayCity}
          country={country}
          region={region}
          latitude={weather.latitude}
          longitude={weather.longitude}
          onRefresh={() => window.location.reload()}
          cached={weather.cached === true}
        />

        <div className="relative z-10 flex-1 overflow-y-auto space-y-4">
          <WeatherCurrent
            temperature={weather.temperature}
            feelsLike={weather.feelsLike}
            condition={translatedDesc}
            conditionIcon={mainIcon}
            maxTemp={weather.maxTempC}
            minTemp={weather.minTempC}
            observationTime={weather.observationTime}
          />

          <WeatherMetrics
            precipMM={weather.precipMM}
            cloudCover={weather.cloudCover}
            uvIndex={weather.uvIndex}
            pressure={weather.pressure}
          />

          <div className="w-full">
            <button
              onClick={toggleDialog}
              className={cn(
                "w-full group flex items-center justify-between px-3.5 py-2.5 rounded-xl bg-muted/50 hover:bg-muted border border-border/30 hover:border-primary/40 active:scale-[0.99] transition-all duration-200"
              )}
              aria-expanded={dialogOpen}
            >
              <div className="flex items-center gap-2 min-w-0">
                <div className="w-6 h-6 rounded-full bg-primary/10 border border-primary/20 flex items-center justify-center text-primary group-hover:bg-primary/20 transition-colors shrink-0">
                  <span className="w-4 h-4">{Icons.insights}</span>
                </div>
                <div className="text-left min-w-0">
                  <span className="font-medium text-sm font-semibold text-foreground group-hover:text-primary transition-colors block truncate">
                    {dialogOpen ? "关闭气象详情" : "查看气象详情"}
                  </span>
                  <span className="font-mono text-[10px] text-muted-foreground block truncate">
                    {dialogOpen ? "点击关闭完整预报与指标" : "展开逐时预报、未来趋势与天象指标"}
                  </span>
                </div>
              </div>
              <div className="flex items-center gap-1.5 text-muted-foreground group-hover:text-primary transition-colors shrink-0">
                <span className="font-mono text-[11px] text-primary/80 hidden sm:inline">24H / 3Days</span>
                <span className="w-5 h-5 shrink-0">
                  {dialogOpen ? Icons.expand_less : Icons.expand_more}
                </span>
              </div>
            </button>
          </div>
        </div>

        <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
          <DialogContent className="max-w-2xl max-h-[90vh] sm:max-w-md" showCloseButton={false}>
            <DialogHeader className="border-b pb-3 flex items-center justify-center relative">
              <div className="text-center">
                <DialogTitle className="text-lg">气象详情</DialogTitle>
                <DialogDescription>详细气象预报与天象指标</DialogDescription>
              </div>
              <Button
                variant="ghost"
                size="icon-sm"
                onClick={() => setDialogOpen(false)}
                className="absolute right-0 top-0 text-muted-foreground hover:text-foreground"
                aria-label="关闭"
              >
                <span className="w-5 h-5">{Icons.close}</span>
              </Button>
            </DialogHeader>
            <div className="p-4 space-y-4 max-h-[calc(90vh-120px)] overflow-y-auto">
              <WeatherHourlyForecastSection
                forecasts={hourlyForecast}
                containerRef={hourlyContainerRef}
              />

              <WeatherDailyTrendSection
                dailyForecasts={weather.dailyForecasts || []}
                condition={translatedDesc}
                conditionIcon={mainIcon}
              />

              <WeatherAstronomy
                sunrise={weather.sunrise}
                sunset={weather.sunset}
                moonrise={weather.moonrise}
                moonset={weather.moonset}
                moonIllumination={weather.moonIllumination}
                moonPhase={weather.moonPhase}
              />

              <WeatherDeepMetrics
                humidity={weather.humidity}
                wind={weather.wind}
                windDirDegree={weather.windDirDegree}
                visibility={weather.visibility}
                visibilityMiles={weather.visibilityMiles}
                pressure={weather.pressure}
                pressureInches={weather.pressureInches}
              />
            </div>
          </DialogContent>
        </Dialog>
      </section>
    </div>
  );
}