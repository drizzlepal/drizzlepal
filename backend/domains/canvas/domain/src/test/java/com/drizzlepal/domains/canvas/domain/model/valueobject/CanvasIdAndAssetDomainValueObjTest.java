package com.drizzlepal.domains.canvas.domain.model.valueobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 画布标识与资产值对象单测。 */
class CanvasIdAndAssetDomainValueObjTest {

    @Test
    void canvasId_shouldKeepValue() {
        CanvasIdDomainValueObj id = new CanvasIdDomainValueObj("shared");

        TestIo.input("value", "shared");
        TestIo.output("value", id.getValue());
        assertEquals("shared", id.getValue());
    }

    @Test
    void canvasId_blankValue_shouldThrow() {
        TestIo.input("value", " ");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new CanvasIdDomainValueObj(" "));
        TestIo.output("message", ex.getMessage());
        assertEquals("画布标识不能为空", ex.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new CanvasIdDomainValueObj(null));
    }

    @Test
    void canvasAsset_shouldExposeAllFields() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 10, 0);
        CanvasAssetDomainValueObj asset = new CanvasAssetDomainValueObj("asset-1", "key-1", "a.png",
                "image/png", 100L, now);

        TestIo.input("assetId", "asset-1");
        TestIo.output("objectKey", asset.getObjectKey());
        assertEquals("asset-1", asset.getId());
        assertEquals("key-1", asset.getObjectKey());
        assertEquals("a.png", asset.getFileName());
        assertEquals("image/png", asset.getMimeType());
        assertEquals(100L, asset.getSizeBytes());
        assertEquals(now, asset.getCreatedAt());
    }

}
