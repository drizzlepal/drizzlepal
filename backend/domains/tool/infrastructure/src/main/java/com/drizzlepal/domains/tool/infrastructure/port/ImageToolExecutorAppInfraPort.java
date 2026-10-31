package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/**
 * 图片处理工具执行器：缩放/裁剪/旋转/翻转/灰度/格式转换/压缩（纯 JDK）。
 *
 * <p>
 * 输入输出均为
 * Base64。参数：{@code imageBase64}、{@code action}（resize/crop/rotate/flip/grayscale/convert）、
 * 以及各动作对应参数（width/height/x/y/angle/direction/format/quality）。
 * </p>
 */
@Component
public class ImageToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "image-process";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String imageBase64 = ExecutorParamsDomainInfraPort.requireStr(params, "imageBase64", "图片");
        String action = ExecutorParamsDomainInfraPort.action(params, "resize");
        BufferedImage source = ImageIoDomainInfraPort.decode(imageBase64);
        BufferedImage result;
        switch (action) {
            case "resize" :
                result = resize(source, params);
                break;
            case "crop" :
                result = crop(source, params);
                break;
            case "rotate" :
                result = rotate(source, params);
                break;
            case "flip" :
                result = flip(source, params);
                break;
            case "grayscale" :
                result = grayscale(source);
                break;
            case "convert" :
                result = source;
                break;
            default :
                throw new ToolExecutionExceptionDomainException("不支持的动作: " + action);
        }
        String format = ImageIoDomainInfraPort.normalizeFormat(ExecutorParamsDomainInfraPort.str(params, "format"));
        float quality = (float) ExecutorParamsDomainInfraPort.intVal(params, "quality", 85) / 100.0f;
        String output = ImageIoDomainInfraPort.encode(result, format, quality);
        return Map.of("imageBase64", output, "width", result.getWidth(), "height", result.getHeight(), "format", format,
                "action", action);
    }

    private BufferedImage resize(BufferedImage source, Map<String, Object> params) {
        int width = ExecutorParamsDomainInfraPort.intVal(params, "width", 0);
        int height = ExecutorParamsDomainInfraPort.intVal(params, "height", 0);
        boolean keepRatio = ExecutorParamsDomainInfraPort.str(params, "keepRatio") == null
                || !"false".equalsIgnoreCase(ExecutorParamsDomainInfraPort.str(params, "keepRatio"));
        if (width <= 0 && height <= 0) {
            throw new ToolExecutionExceptionDomainException("resize 需要 width 或 height");
        }
        if (width <= 0) {
            width = (int) Math.round(source.getWidth() * (height / (double) source.getHeight()));
        } else if (height <= 0 && keepRatio) {
            height = (int) Math.round(source.getHeight() * (width / (double) source.getWidth()));
        } else if (height <= 0) {
            height = source.getHeight();
        }
        return scale(source, width, height);
    }

    private BufferedImage crop(BufferedImage source, Map<String, Object> params) {
        int x = ExecutorParamsDomainInfraPort.intVal(params, "x", 0);
        int y = ExecutorParamsDomainInfraPort.intVal(params, "y", 0);
        int width = ExecutorParamsDomainInfraPort.intVal(params, "width", source.getWidth());
        int height = ExecutorParamsDomainInfraPort.intVal(params, "height", source.getHeight());
        if (x < 0 || y < 0 || width <= 0 || height <= 0 || x + width > source.getWidth()
                || y + height > source.getHeight()) {
            throw new ToolExecutionExceptionDomainException("裁剪区域超出图片范围");
        }
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(source, 0, 0, width, height, x, y, x + width, y + height, null);
        graphics.dispose();
        return result;
    }

    private BufferedImage rotate(BufferedImage source, Map<String, Object> params) {
        double angle = Double.parseDouble(String.valueOf(params.getOrDefault("angle", 0)));
        double radians = Math.toRadians(angle);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        int width = source.getWidth();
        int height = source.getHeight();
        int newWidth = (int) Math.floor(Math.abs(width * cos) + Math.abs(height * sin));
        int newHeight = (int) Math.floor(Math.abs(width * sin) + Math.abs(height * cos));
        BufferedImage result = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.translate((newWidth - width) / 2.0, (newHeight - height) / 2.0);
        graphics.rotate(radians, width / 2.0, height / 2.0);
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        return result;
    }

    private BufferedImage flip(BufferedImage source, Map<String, Object> params) {
        String direction = ExecutorParamsDomainInfraPort.action(params, "horizontal");
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        if ("vertical".equals(direction)) {
            graphics.scale(1, -1);
            graphics.drawImage(source, 0, -height, null);
        } else {
            graphics.scale(-1, 1);
            graphics.drawImage(source, -width, 0, null);
        }
        graphics.dispose();
        return result;
    }

    private BufferedImage grayscale(BufferedImage source) {
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(source, 0, 0, Color.WHITE, null);
        graphics.dispose();
        for (int x = 0; x < result.getWidth(); x++) {
            for (int y = 0; y < result.getHeight(); y++) {
                int rgb = result.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int gray = (int) (0.299 * r + 0.587 * g + 0.114 * b);
                int grayRgb = (gray << 16) | (gray << 8) | gray;
                result.setRGB(x, y, grayRgb);
            }
        }
        return result;
    }

    private BufferedImage scale(BufferedImage source, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(source, 0, 0, width, height, null);
        graphics.dispose();
        return result;
    }

}
