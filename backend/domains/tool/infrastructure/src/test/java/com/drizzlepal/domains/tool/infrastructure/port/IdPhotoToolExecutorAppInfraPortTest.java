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

/** 证件照执行器测试（异常分支 + 基本尺寸解析）。 */
class IdPhotoToolExecutorAppInfraPortTest {

    private static String pngBase64() throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", bos);
        return Base64.getEncoder().encodeToString(bos.toByteArray());
    }

    private final IdPhotoToolExecutorAppInfraPort executor = new IdPhotoToolExecutorAppInfraPort();

    @Test
    void execute_oneInch_defaultBackground() throws Exception {
        Map<String, Object> params = Map.of("action", "id-photo", "imageBase64", pngBase64(), "preset", "一寸",
                "format", "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("imageBase64"));
        TestIo.output("width", result.get("width"));
        Assertions.assertNotNull(result.get("imageBase64"));
        Assertions.assertEquals(295, result.get("width"));
        Assertions.assertEquals(413, result.get("height"));
    }

    @Test
    void execute_customWidthHeight() throws Exception {
        Map<String, Object> params = Map.of("action", "id-photo", "imageBase64", pngBase64(), "width", 100, "height",
                100);
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("width", result.get("width"));
        Assertions.assertEquals(100, result.get("width"));
        Assertions.assertEquals(100, result.get("height"));
    }

    @Test
    void execute_backgroundColor_hex3() throws Exception {
        Map<String, Object> params = Map.of("action", "id-photo", "imageBase64", pngBase64(), "backgroundColor",
                "#f00", "format", "png");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("imageBase64"));
        Assertions.assertNotNull(result.get("imageBase64"));
    }

    @Test
    void unknownPreset_throws() throws Exception {
        Map<String, Object> params = Map.of("action", "id-photo", "imageBase64", pngBase64(), "preset", "未知规格");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("未知证件照规格"));
    }

    @Test
    void invalidBackgroundColor_throws() throws Exception {
        Map<String, Object> params = Map.of("action", "id-photo", "imageBase64", pngBase64(), "backgroundColor",
                "not-a-color");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("背景色格式错误"));
    }

    @Test
    void missingImage_throws() {
        Map<String, Object> params = Map.of("action", "id-photo", "preset", "一寸");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("图片不能为空"));
    }
}
