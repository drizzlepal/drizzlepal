package com.drizzlepal.domains.tool.infrastructure.port;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 图像 IO 工具测试（静态方法）。 */
class ImageIoDomainInfraPortTest {

    private static String pngBase64() throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", bos);
        return Base64.getEncoder().encodeToString(bos.toByteArray());
    }

    @Test
    void normalizeFormat_nullBlankJpgSupported() {
        TestIo.input("format", "null");
        Assertions.assertEquals("png", ImageIoDomainInfraPort.normalizeFormat(null));
        TestIo.output("result", "png");

        TestIo.input("format", "blank");
        Assertions.assertEquals("png", ImageIoDomainInfraPort.normalizeFormat("   "));
        TestIo.output("result", "png");

        TestIo.input("format", "jpg");
        Assertions.assertEquals("jpeg", ImageIoDomainInfraPort.normalizeFormat("jpg"));
        TestIo.output("result", "jpeg");

        TestIo.input("format", "PNG");
        Assertions.assertEquals("png", ImageIoDomainInfraPort.normalizeFormat("PNG"));
        TestIo.output("result", "png");

        TestIo.input("format", "gif");
        Assertions.assertEquals("gif", ImageIoDomainInfraPort.normalizeFormat("gif"));
        TestIo.output("result", "gif");
    }

    @Test
    void normalizeFormat_unsupported_throws() {
        TestIo.input("format", "webp");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class,
                () -> ImageIoDomainInfraPort.normalizeFormat("webp"));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("不支持的图片格式"));
    }

    @Test
    void decode_validPng() throws Exception {
        TestIo.input("base64", pngBase64());
        BufferedImage image = ImageIoDomainInfraPort.decode(pngBase64());
        TestIo.output("image", image);
        Assertions.assertNotNull(image);
        Assertions.assertEquals(10, image.getWidth());
        Assertions.assertEquals(10, image.getHeight());
    }

    @Test
    void decode_invalidBase64_throws() {
        TestIo.input("base64", "not-base64!!!");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class,
                () -> ImageIoDomainInfraPort.decode("not-base64!!!"));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("Base64 解码失败"));
    }

    @Test
    void encode_pngAndJpeg() {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);

        TestIo.input("format", "png");
        String png = ImageIoDomainInfraPort.encode(image, "png", 0.8f);
        TestIo.output("pngLen", png.length());
        Assertions.assertNotNull(png);

        TestIo.input("format", "jpeg");
        String jpeg = ImageIoDomainInfraPort.encode(image, "jpeg", 0.5f);
        TestIo.output("jpegLen", jpeg.length());
        Assertions.assertNotNull(jpeg);
    }
}
