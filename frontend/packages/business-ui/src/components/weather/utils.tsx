"use client";

export function getUvLevel(uvIndex: string): { label: string; color: string } {
  const uv = parseInt(uvIndex, 10);
  if (isNaN(uv)) return { label: "未知", color: "text-muted-foreground" };
  if (uv <= 2) return { label: "低", color: "text-emerald-400" };
  if (uv <= 5) return { label: "中", color: "text-yellow-400" };
  if (uv <= 7) return { label: "高", color: "text-orange-400" };
  if (uv <= 10) return { label: "极高", color: "text-red-400" };
  return { label: "极端", color: "text-purple-400" };
}

export function formatValue(
  val: string | number | undefined | null,
  unit: string = "",
  fallback: string = "--"
): string {
  if (val === undefined || val === null || val === "") return fallback;
  const num = typeof val === "number" ? val : parseFloat(String(val).replace(/[^\d.-]/g, ""));
  if (isNaN(num)) return fallback;
  return `${num.toString()}${unit ? ` ${unit}` : ""}`;
}

export function extractValue(str: string, suffix: string): string {
  if (!str || str === "N/A" || str === "--") return "--";
  return str.replace(suffix, "");
}

export function hasValue(str: string | undefined): boolean {
  return !!str && str !== "N/A" && str !== "--";
}

export function getWeatherCodeIcon(code: string, isDay: boolean = true): string {
  const c = parseInt(code, 10);
  if (isNaN(c)) return "cloud";
  const nightClear = !isDay && (c === 113 || c === 116);
  if (c >= 200 && c < 300) return "cloud_lightning";
  if (c >= 300 && c < 400) return "cloud_rain";
  if (c >= 500 && c < 600) return "cloud_rain";
  if (c >= 600 && c < 700) return "cloud_snow";
  if (c >= 700 && c < 800) return "foggy";
  if (c === 800) return nightClear ? "nightlight_round" : "wb_sunny";
  if (c > 800) return "cloud";
  if (c === 113) return nightClear ? "nightlight_round" : "wb_sunny";
  if (c === 116) return "partly_cloudy_day";
  if (c === 119 || c === 122) return "cloud";
  if ([143, 146, 149, 248, 260].includes(c)) return "foggy";
  if ([176, 179, 182, 185, 263, 266, 281, 284, 293, 296, 299, 302, 305, 308, 311, 314, 317].includes(c))
    return "cloud_rain";
  if ([179, 182, 185, 227, 230, 320, 323, 326, 329, 332, 335, 338, 350, 368, 371, 374, 377, 392, 395].includes(c))
    return "cloud_snow";
  if ([200, 386, 389].includes(c)) return "cloud_lightning";
  return "cloud";
}

export function getWeatherIcon(description: string): string {
  const desc = description.toLowerCase();
  if (desc.includes("雨") || desc.includes("rain") || desc.includes("drizzle")) return "cloud_rain";
  if (desc.includes("雪") || desc.includes("snow")) return "cloud_snow";
  if (desc.includes("雷") || desc.includes("thunder")) return "cloud_lightning";
  if (desc.includes("云") || desc.includes("阴") || desc.includes("cloud") || desc.includes("overcast")) return "cloud";
  if (desc.includes("雾") || desc.includes("霾") || desc.includes("fog") || desc.includes("haze") || desc.includes("smog") || desc.includes("烟")) return "foggy";
  return "wb_sunny";
}

export function getMoonIcon(phase?: string): string {
  if (!phase) return "circle";
  const p = phase.toLowerCase();
  if (p.includes("new")) return "new_moon";
  if (p.includes("waxing") && p.includes("crescent")) return "waxing_crescent_moon";
  if (p.includes("first quarter") || (p.includes("quarter") && p.includes("waxing"))) return "first_quarter_moon";
  if (p.includes("waxing") && p.includes("gibbous")) return "waxing_gibbous_moon";
  if (p.includes("full")) return "full_moon";
  if (p.includes("waning") && p.includes("gibbous")) return "waning_gibbous_moon";
  if (p.includes("last quarter") || (p.includes("quarter") && p.includes("waning"))) return "last_quarter_moon";
  if (p.includes("waning") && p.includes("crescent")) return "waning_crescent_moon";
  return "circle";
}

export function translateMoonPhase(phase?: string): string {
  if (!phase) return "未知";
  const p = phase.toLowerCase();
  if (p.includes("new")) return "新月";
  if (p.includes("waxing") && p.includes("crescent")) return "峨眉月";
  if (p.includes("first quarter") || (p.includes("quarter") && p.includes("waxing"))) return "上弦月";
  if (p.includes("waxing") && p.includes("gibbous")) return "盈凸月";
  if (p.includes("full")) return "满月";
  if (p.includes("waning") && p.includes("gibbous")) return "亏凸月";
  if (p.includes("last quarter") || (p.includes("quarter") && p.includes("waning"))) return "下弦月";
  if (p.includes("waning") && p.includes("crescent")) return "残月";
  return phase;
}

export function calculateDayLength(sunrise?: string, sunset?: string): string {
  if (!sunrise || !sunset) return "--";
  try {
    const srParts = sunrise.split(":").map(Number);
    const ssParts = sunset.split(":").map(Number);
    if (srParts.length < 2 || ssParts.length < 2) return "--";
    const [srH, srM] = srParts;
    const [ssH, ssM] = ssParts;
    if (srH === undefined || srM === undefined || ssH === undefined || ssM === undefined) return "--";
    const sr = srH * 60 + srM;
    const ss = ssH * 60 + ssM;
    let diff = ss - sr;
    if (diff < 0) diff += 24 * 60;
    const h = Math.floor(diff / 60);
    const m = diff % 60;
    return `${h}h ${m}m`;
  } catch {
    return "--";
  }
}

export interface HourlyForecast {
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

export function parseHourlyForecast(hourlyRaw: string): HourlyForecast[] {
  try {
    const data = JSON.parse(hourlyRaw);
    if (!Array.isArray(data)) return [];
    return data.map((h: Record<string, unknown>) => ({
      time: String(h.time || ""),
      tempC: String(h.tempC || ""),
      tempF: String(h.tempF || ""),
      feelsLikeC: String(h.FeelsLikeC || h.feelsLikeC || ""),
      feelsLikeF: String(h.FeelsLikeF || h.feelsLikeF || ""),
      weatherDesc: (() => {
        const wd = h.weatherDesc;
        if (Array.isArray(wd) && wd[0] && typeof wd[0] === 'object' && 'value' in wd[0]) return String(wd[0].value);
        if (typeof wd === 'string') return wd;
        return "";
      })(),
      weatherCode: String(h.weatherCode || ""),
      precipMM: String(h.precipMM || ""),
      humidity: String(h.humidity || ""),
      windKmph: String(h.windspeedKmph || h.windKmph || ""),
      windDir: String(h.winddir16Point || h.windDir || ""),
      uvIndex: String(h.uvIndex || ""),
      visibility: String(h.visibility || ""),
      cloudCover: String(h.cloudcover || h.cloudCover || ""),
    }));
  } catch {
    return [];
  }
}

export interface DailyForecast {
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
}