package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;

import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 图像 IO 工具：Base64 与 BufferedImage 互转、格式探测、质量压缩。 */
final class ImageIoDomainInfraPort implements InfrastructurePort {

    /** 支持的输入/输出格式。 */
    static final Set<String> SUPPORTED_FORMATS = Set.of("png", "jpeg", "jpg", "gif", "bmp", "wbmp");

    private ImageIoDomainInfraPort() {}

    /**
     * 从 Base64 解码图像（支持 data URI 前缀）。
     *
     * @param base64
     *        Base64 字符串
     * @return 缓冲图像
     */
    static BufferedImage decode(String base64) {
        String cleaned = base64.trim();
        int comma = cleaned.indexOf(',');
        if (cleaned.startsWith("data:") && comma > 0) {
            cleaned = cleaned.substring(comma + 1);
        }
        cleaned = cleaned.replaceAll("\\s", "");
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(cleaned);
        } catch (IllegalArgumentException ex) {
            throw new ToolExecutionExceptionDomainException("图片 Base64 解码失败", ex);
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new ToolExecutionExceptionDomainException("无法识别的图片格式（支持 PNG/JPEG/GIF/BMP）");
            }
            return image;
        } catch (IOException ex) {
            throw new ToolExecutionExceptionDomainException("图片读取失败", ex);
        }
    }

    /**
     * 编码图像为 Base64（JPEG 带质量压缩，其余默认质量）。
     *
     * @param image
     *        缓冲图像
     * @param format
     *        输出格式（png/jpeg/gif/bmp）
     * @param quality
     *        JPEG 质量 0~1（对非 JPEG 无效）
     * @return Base64 字符串
     */
    static String encode(BufferedImage image, String format, float quality) {
        String normalized = normalizeFormat(format);
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            if ("jpeg".equals(normalized) || "jpg".equals(normalized)) {
                BufferedImage rgbImage = toRgb(image);
                ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
                ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(clampQuality(quality));
                writer.setOutput(new MemoryCacheImageOutputStream(buffer));
                writer.write(null, new javax.imageio.IIOImage(rgbImage, null, null), param);
                writer.dispose();
            } else {
                if (!ImageIO.write(image, normalized, buffer)) {
                    throw new ToolExecutionExceptionDomainException("不支持的输出格式: " + format);
                }
            }
            return Base64.getEncoder().encodeToString(buffer.toByteArray());
        } catch (IOException ex) {
            throw new ToolExecutionExceptionDomainException("图片编码失败", ex);
        }
    }

    /**
     * 规范化图片格式名（空值回落 png，jpg 归一为 jpeg）。
     *
     * @param format
     *        原始格式名，可为 null/空白
     * @return 规范化后的格式名
     */
    static String normalizeFormat(String format) {
        if (format == null || format.isBlank()) {
            return "png";
        }
        String normalized = format.trim().toLowerCase(Locale.ROOT);
        if ("jpg".equals(normalized)) {
            return "jpeg";
        }
        if (!SUPPORTED_FORMATS.contains(normalized)) {
            throw new ToolExecutionExceptionDomainException("不支持的图片格式: " + format + "（支持 png/jpeg/gif/bmp）");
        }
        return normalized;
    }

    /** JPEG 需 RGB 无 alpha 通道。 */
    private static BufferedImage toRgb(BufferedImage image) {
        if (image.getType() == BufferedImage.TYPE_INT_RGB) {
            return image;
        }
        BufferedImage rgb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        rgb.createGraphics().drawImage(image, 0, 0, java.awt.Color.WHITE, null);
        return rgb;
    }

    private static float clampQuality(float quality) {
        if (Float.isNaN(quality)) {
            return 0.85f;
        }
        return Math.max(0.05f, Math.min(1.0f, quality));
    }

}
