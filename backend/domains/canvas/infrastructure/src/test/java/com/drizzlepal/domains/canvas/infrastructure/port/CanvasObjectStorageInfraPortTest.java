package com.drizzlepal.domains.canvas.infrastructure.port;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 画布对象存储端口单测：代理地址拼装与失败包装。 */
class CanvasObjectStorageInfraPortTest {

    @Test
    void buildAssetProxyUrl_shouldNormalizeBaseUrl() {
        CanvasObjectStorageInfraPort normal = new CanvasObjectStorageInfraPort("http://127.0.0.1:1",
                "/api/canvases", "key", "secret", "bucket");
        CanvasObjectStorageInfraPort trailing = new CanvasObjectStorageInfraPort("http://127.0.0.1:1",
                "/api/canvases/", "key", "secret", "bucket");
        CanvasObjectStorageInfraPort blank = new CanvasObjectStorageInfraPort("http://127.0.0.1:1", " ", "key",
                "secret", "bucket");
        CanvasObjectStorageInfraPort nullBase = new CanvasObjectStorageInfraPort("http://127.0.0.1:1", null, "key",
                "secret", "bucket");

        TestIo.input("baseUrl", "/api/canvases/");
        TestIo.output("normal", normal.buildAssetProxyUrl("asset-1"));
        assertEquals("/api/canvases/assets/asset-1/raw", normal.buildAssetProxyUrl("asset-1"));
        assertEquals("/api/canvases/assets/asset-1/raw", trailing.buildAssetProxyUrl("asset-1"));
        assertEquals("/api/canvases/assets/asset-1/raw", blank.buildAssetProxyUrl("asset-1"));
        assertEquals("/api/canvases/assets/asset-1/raw", nullBase.buildAssetProxyUrl("asset-1"));
    }

    @Test
    void operations_shouldWrapStorageFailure() {
        CanvasObjectStorageInfraPort port = new CanvasObjectStorageInfraPort("http://127.0.0.1:1", "/api/canvases",
                "key", "secret", "bucket");

        TestIo.input("endpoint", "http://127.0.0.1:1");
        RuntimeException putError = assertThrows(RuntimeException.class,
                () -> port.putObject("a/b.png", new ByteArrayInputStream(new byte[] { 1 }), 1L, "image/png"));
        RuntimeException getError = assertThrows(RuntimeException.class, () -> port.getObject("a/b.png"));
        TestIo.output("putError", putError.getMessage());
        assertEquals("上传画布对象存储失败 objectKey=a/b.png", putError.getMessage());
        assertEquals("读取画布对象存储失败 objectKey=a/b.png", getError.getMessage());
    }

}
