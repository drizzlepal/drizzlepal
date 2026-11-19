"use client";

import { WeatherWidget as BusinessWeatherWidget } from "@workspace/business-ui/components/weather";

interface WeatherWidgetProps {
  defaultCity?: string;
  className?: string;
}

export function WeatherWidget({ defaultCity = "北京", className }: WeatherWidgetProps) {
  return <BusinessWeatherWidget defaultCity={defaultCity} className={className} />;
}