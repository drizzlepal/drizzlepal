package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/**
 * 证件照工具执行器：标准尺寸套版 + 背景色替换 + 格式转换（纯 JDK）。
 *
 * <p>
 * 参数：{@code imageBase64}、{@code preset}（一寸/二寸/小二寸/大一寸/护照/美国签证等，或自定义
 * width/height）、{@code backgroundColor}（如
 * #ffffff）、{@code format}、{@code quality}。
 * </p>
 */
@Component
public class IdPhotoToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    /** 证件照规格尺寸表（规格名 -> {宽,高}）。 */
    private static final Map<String, int[]> PRESETS = Map.ofEntries(Map.entry("一寸", new int[]{ 295, 413 }),
            Map.entry("二寸", new int[]{ 413, 579 }), Map.entry("小二寸", new int[]{ 390, 567 }),
            Map.entry("大一寸", new int[]{ 390, 567 }), Map.entry("护照", new int[]{ 390, 567 }),
            Map.entry("美国签证", new int[]{ 600, 600 }), Map.entry("日本签证", new int[]{ 413, 531 }),
            Map.entry("小一寸", new int[]{ 260, 378 }), Map.entry("五寸", new int[]{ 1050, 1500 }));

    /** 可用证件照规格名称集合。 */
    private static final Set<String> PRESET_NAMES = PRESETS.keySet();

    @Override
    public String code() {
        return "id-photo";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String imageBase64 = ExecutorParamsDomainInfraPort.requireStr(params, "imageBase64", "图片");
        BufferedImage source = ImageIoDomainInfraPort.decode(imageBase64);
        int[] size = resolveSize(params);
        int width = size[0];
        int height = size[1];
        Color background = parseColor(ExecutorParamsDomainInfraPort.str(params, "backgroundColor"), Color.WHITE);
        BufferedImage framed = frame(source, width, height, background);
        String format = ImageIoDomainInfraPort.normalizeFormat(ExecutorParamsDomainInfraPort.str(params, "format"));
        float quality = (float) ExecutorParamsDomainInfraPort.intVal(params, "quality", 90) / 100.0f;
        String output = ImageIoDomainInfraPort.encode(framed, format, quality);
        return Map.of("imageBase64", output, "width", width, "height", height, "format", format, "pixels",
                width + "x" + height);
    }

    private int[] resolveSize(Map<String, Object> params) {
        String preset = ExecutorParamsDomainInfraPort.str(params, "preset");
        int width = ExecutorParamsDomainInfraPort.intVal(params, "width", 0);
        int height = ExecutorParamsDomainInfraPort.intVal(params, "height", 0);
        if (width > 0 && height > 0) {
            return new int[]{ width, height };
        }
        if (preset != null && !preset.isBlank()) {
            int[] size = PRESETS.get(preset.trim());
            if (size == null) {
                throw new ToolExecutionExceptionDomainException(
                        "未知证件照规格: " + preset + "（可用: " + String.join("/", PRESET_NAMES) + "）");
            }
            return size;
        }
        return new int[]{ 295, 413 };
    }

    private BufferedImage frame(BufferedImage source, int width, int height, Color background) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(background);
        graphics.fillRect(0, 0, width, height);
        // 等比缩放并居中，保持人物主体
        double scale = Math.min(width / (double) source.getWidth(), height / (double) source.getHeight());
        int drawWidth = (int) Math.round(source.getWidth() * scale);
        int drawHeight = (int) Math.round(source.getHeight() * scale);
        int offsetX = (width - drawWidth) / 2;
        int offsetY = (height - drawHeight) / 2;
        graphics.drawImage(source, offsetX, offsetY, drawWidth, drawHeight, null);
        graphics.dispose();
        return result;
    }

    private Color parseColor(String value, Color fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            String hex = value.trim().replaceFirst("^#", "");
            if (hex.length() == 3) {
                hex = "" + hex.charAt(0) + hex.charAt(0) + hex.charAt(1) + hex.charAt(1) + hex.charAt(2)
                        + hex.charAt(2);
            }
            return new Color(Integer.parseInt(hex, 16));
        } catch (NumberFormatException ex) {
            throw new ToolExecutionExceptionDomainException("背景色格式错误: " + value + "（应为 #RRGGBB）");
        }
    }

}
