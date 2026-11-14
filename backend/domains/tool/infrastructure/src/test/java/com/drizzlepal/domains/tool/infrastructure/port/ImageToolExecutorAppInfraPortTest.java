package com.drizzlepal.domains.tool.infrastructure.port;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Map;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 图片处理执行器测试。 */
class ImageToolExecutorAppInfraPortTest {

    private static String pngBase64() throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", bos);
        return Base64.getEncoder().encodeToString(bos.toByteArray());
    }

    private final ImageToolExecutorAppInfraPort executor = new ImageToolExecutorAppInfraPort();

    @Test
    void resize_withWidthAndHeight() throws Exception {
        String imageBase64 = pngBase64();
        Map<String, Object> params = Map.of("action", "resize", "imageBase64", imageBase64, "width",
                50, "height", 50, "format", "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("width", result.get("width"));
        TestIo.output("height", result.get("height"));
        Assertions.assertEquals(50, result.get("width"));
        Assertions.assertEquals(50, result.get("height"));
    }

    @Test
    void convert_passthrough() throws Exception {
        String imageBase64 = pngBase64();
        Map<String, Object> params = Map.of("action", "convert", "imageBase64", imageBase64, "format", "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("imageBase64"));
        Assertions.assertNotNull(result.get("imageBase64"));
    }

    @Test
    void grayscale() throws Exception {
        String imageBase64 = pngBase64();
        Map<String, Object> params = Map.of("action", "grayscale", "imageBase64", imageBase64, "format", "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("imageBase64"));
        Assertions.assertNotNull(result.get("imageBase64"));
    }

    @Test
    void flip_horizontal() throws Exception {
        String imageBase64 = pngBase64();
        Map<String, Object> params = Map.of("action", "flip", "imageBase64", imageBase64, "format", "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("imageBase64"));
        Assertions.assertNotNull(result.get("imageBase64"));
    }

    @Test
    void unsupportedAction_throws() throws Exception {
        String imageBase64 = pngBase64();
        Map<String, Object> params = Map.of("action", "blur", "imageBase64", imageBase64);
        TestIo.input("action", "blur");
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("不支持的动作"));
    }

    @Test
    void resize_missingDimension_throws() throws Exception {
        String imageBase64 = pngBase64();
        Map<String, Object> params = Map.of("action", "resize", "imageBase64", imageBase64);
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("resize 需要 width 或 height"));
    }

    @Test
    void missingImage_throws() {
        Map<String, Object> params = Map.of("action", "resize", "width", 50);
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("图片不能为空"));
    }

    @Test
    void crop_validRegion() throws Exception {
        Map<String, Object> params = Map.of("action", "crop", "imageBase64", pngBase64(), "x", 2, "y", 2, "width",
                5, "height", 5, "format", "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("width", result.get("width"));
        TestIo.output("height", result.get("height"));
        Assertions.assertEquals(5, result.get("width"));
        Assertions.assertEquals(5, result.get("height"));
    }

    @Test
    void crop_outOfRange_throws() throws Exception {
        Map<String, Object> params = Map.of("action", "crop", "imageBase64", pngBase64(), "x", 100, "y", 0, "width",
                5, "height", 5);
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("裁剪区域超出图片范围"));
    }

    @Test
    void rotate_angle90() throws Exception {
        Map<String, Object> params = Map.of("action", "rotate", "imageBase64", pngBase64(), "angle", 90, "format",
                "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("width", result.get("width"));
        Assertions.assertNotNull(result.get("imageBase64"));
    }

    @Test
    void resize_onlyWidth_keepRatio() throws Exception {
        Map<String, Object> params = Map.of("action", "resize", "imageBase64", pngBase64(), "width", 20, "format",
                "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("width", result.get("width"));
        TestIo.output("height", result.get("height"));
        Assertions.assertEquals(20, result.get("width"));
        Assertions.assertEquals(20, result.get("height"));
    }

    @Test
    void resize_onlyWidth_noKeepRatio() throws Exception {
        Map<String, Object> params = Map.of("action", "resize", "imageBase64", pngBase64(), "width", 20,
                "keepRatio", "false", "format", "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("width", result.get("width"));
        TestIo.output("height", result.get("height"));
        Assertions.assertEquals(20, result.get("width"));
        Assertions.assertEquals(10, result.get("height"));
    }

    @Test
    void resize_onlyHeight() throws Exception {
        Map<String, Object> params = Map.of("action", "resize", "imageBase64", pngBase64(), "height", 20, "format",
                "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("width", result.get("width"));
        TestIo.output("height", result.get("height"));
        Assertions.assertEquals(20, result.get("width"));
        Assertions.assertEquals(20, result.get("height"));
    }
}
