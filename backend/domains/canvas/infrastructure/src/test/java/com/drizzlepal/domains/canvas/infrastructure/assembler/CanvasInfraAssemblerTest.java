package com.drizzlepal.domains.canvas.infrastructure.assembler;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.canvas.domain.model.aggregate.CanvasDomainAggregate;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasAssetDomainValueObj;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;
import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasAssetInfraDataObj;
import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasInfraDataObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 画布基础设施装配器单测。 */
class CanvasInfraAssemblerTest {

    @Test
    void canvasAssembler_toDomain_shouldHandleNullAndMapAllFields() {
        CanvasInfraAssembler assembler = new CanvasInfraAssembler();

        TestIo.input("dataObject", null);
        assertNull(assembler.toDomain(null));
        CanvasInfraDataObj dataObject = new CanvasInfraDataObj();
        dataObject.setId("shared");
        dataObject.setSceneJson("{\"a\":1}");
        dataObject.setVersion(2L);
        dataObject.setDeleted(true);
        dataObject.setDeletedBy("operator-1");
        dataObject.setDeletedAt(LocalDateTime.of(2026, 1, 3, 10, 0));
        dataObject.setCreatedAt(LocalDateTime.of(2026, 1, 1, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 10, 0));
        dataObject.setCreatedBy("operator-1");
        dataObject.setUpdatedBy("operator-1");

        CanvasDomainAggregate result = assembler.toDomain(dataObject);

        TestIo.output("sceneJson", result.getSceneJson());
        assertEquals("shared", result.getId().getValue());
        assertEquals("{\"a\":1}", result.getSceneJson());
        assertEquals(2L, result.getVersion());
        assertTrue(result.isDeleted());
        assertEquals("operator-1", result.getDeletedBy());
        assertEquals(dataObject.getCreatedAt(), result.getCreatedAt());
    }

    @Test
    void canvasAssembler_toDataObject_shouldMapAllFields() {
        CanvasInfraAssembler assembler = new CanvasInfraAssembler();
        CanvasDomainAggregate canvas = new CanvasDomainAggregate(new CanvasIdDomainValueObj("shared"),
                "{\"a\":1}", 3L);

        TestIo.input("canvasId", "shared");
        CanvasInfraDataObj dataObject = assembler.toDataObject(canvas);
        TestIo.output("sceneJson", dataObject.getSceneJson());
        assertEquals("shared", dataObject.getId());
        assertEquals("{\"a\":1}", dataObject.getSceneJson());
        assertEquals(3L, dataObject.getVersion());
    }

    @Test
    void assetAssembler_shouldMapBothDirections() {
        CanvasAssetInfraAssembler assembler = new CanvasAssetInfraAssembler();
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 10, 0);
        CanvasAssetDomainValueObj asset = new CanvasAssetDomainValueObj("asset-1", "key-1", "a.png",
                "image/png", 12L, now);

        TestIo.input("assetId", "asset-1");
        CanvasAssetInfraDataObj dataObject = assembler.toDataObject(asset);
        dataObject.setCreatedAt(now);
        CanvasAssetDomainValueObj result = assembler.toDomain(dataObject);
        TestIo.output("fileName", result.getFileName());
        assertEquals("asset-1", dataObject.getId());
        assertEquals("key-1", dataObject.getObjectKey());
        assertEquals("a.png", dataObject.getFileName());
        assertEquals("image/png", dataObject.getMimeType());
        assertEquals(12L, dataObject.getSizeBytes());
        assertEquals("asset-1", result.getId());
        assertEquals("key-1", result.getObjectKey());
        assertEquals("a.png", result.getFileName());
        assertEquals("image/png", result.getMimeType());
        assertEquals(12L, result.getSizeBytes());
        assertEquals(now, result.getCreatedAt());
        assertNull(assembler.toDomain(null));
    }

}
