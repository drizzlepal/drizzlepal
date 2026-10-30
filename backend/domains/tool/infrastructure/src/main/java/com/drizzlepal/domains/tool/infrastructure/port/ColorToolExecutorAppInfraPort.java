package com.drizzlepal.domains.tool.infrastructure.port;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 颜色格式转换工具执行器（HEX/RGB/HSL/HSV 互转）。 */
@Component
public  class ColorToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "color-convert";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String color = ExecutorParamsDomainInfraPort.requireStr(params, "color", "颜色值");
        int[] rgb = parseToRgb(color.trim());
        int r = rgb[0];
        int g = rgb[1];
        int b = rgb[2];
        double[] hsl = rgbToHsl(r, g, b);
        double[] hsv = rgbToHsv(r, g, b);
        return Map.of("hex", toHex(r, g, b), "rgb", "rgb(" + r + ", " + g + ", " + b + ")", "rgbArray",
                new int[] { r, g, b }, "hsl",
                "hsl(" + Math.round(hsl[0]) + ", " + Math.round(hsl[1]) + "%, " + Math.round(hsl[2]) + "%)", "hsv",
                "hsv(" + Math.round(hsv[0]) + ", " + Math.round(hsv[1]) + "%, " + Math.round(hsv[2]) + "%)", "r", r,
                "g", g, "b", b);
    }

    private int[] parseToRgb(String color) {
        String value = color.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        if (value.matches("[0-9a-fA-F]{3}")) {
            String expanded = "" + value.charAt(0) + value.charAt(0) + value.charAt(1) + value.charAt(1)
                    + value.charAt(2) + value.charAt(2);
            value = expanded;
        }
        if (value.matches("[0-9a-fA-F]{6}")) {
            return new int[] { Integer.parseInt(value.substring(0, 2), 16), Integer.parseInt(value.substring(2, 4), 16),
                    Integer.parseInt(value.substring(4, 6), 16) };
        }
        String lower = value.toLowerCase(Locale.ROOT);
        if (lower.startsWith("rgb")) {
            String inner = value.substring(value.indexOf('(') + 1, value.indexOf(')'));
            String[] parts = inner.split(",");
            if (parts.length >= 3) {
                return new int[] { clamp(parts[0]), clamp(parts[1]), clamp(parts[2]) };
            }
        }
        throw new ToolExecutionExceptionDomainException("无法解析颜色值: " + color + "（支持 #RGB/#RRGGBB/rgb(r,g,b)）");
    }

    private int clamp(String part) {
        double value = Double.parseDouble(part.trim().replace("%", ""));
        return (int) Math.max(0, Math.min(255, Math.round(value)));
    }

    private double[] rgbToHsl(int r, int g, int b) {
        double rf = r / 255.0;
        double gf = g / 255.0;
        double bf = b / 255.0;
        double max = Math.max(rf, Math.max(gf, bf));
        double min = Math.min(rf, Math.min(gf, bf));
        double l = (max + min) / 2.0;
        double h = 0;
        double s = 0;
        if (max != min) {
            double d = max - min;
            s = l > 0.5 ? d / (2.0 - max - min) : d / (max + min);
            if (max == rf) {
                h = (gf - bf) / d + (gf < bf ? 6 : 0);
            } else if (max == gf) {
                h = (bf - rf) / d + 2;
            } else {
                h = (rf - gf) / d + 4;
            }
            h /= 6.0;
        }
        return new double[] { h * 360, s * 100, l * 100 };
    }

    private double[] rgbToHsv(int r, int g, int b) {
        double rf = r / 255.0;
        double gf = g / 255.0;
        double bf = b / 255.0;
        double max = Math.max(rf, Math.max(gf, bf));
        double min = Math.min(rf, Math.min(gf, bf));
        double v = max;
        double d = max - min;
        double s = max == 0 ? 0 : d / max;
        double h = 0;
        if (d != 0) {
            if (max == rf) {
                h = (gf - bf) / d + (gf < bf ? 6 : 0);
            } else if (max == gf) {
                h = (bf - rf) / d + 2;
            } else {
                h = (rf - gf) / d + 4;
            }
            h /= 6.0;
        }
        return new double[] { h * 360, s * 100, v * 100 };
    }

    private String toHex(int r, int g, int b) {
        return String.format(Locale.ROOT, "#%02x%02x%02x", r, g, b);
    }

}
