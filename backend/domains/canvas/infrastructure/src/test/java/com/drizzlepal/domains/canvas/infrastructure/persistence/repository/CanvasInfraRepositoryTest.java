package com.drizzlepal.domains.canvas.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.canvas.domain.exception.CanvasVersionConflictExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.model.aggregate.CanvasDomainAggregate;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasAssetDomainValueObj;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;
import com.drizzlepal.domains.canvas.infrastructure.assembler.CanvasAssetInfraAssembler;
import com.drizzlepal.domains.canvas.infrastructure.assembler.CanvasInfraAssembler;
import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasAssetInfraDataObj;
import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasInfraDataObj;
import com.drizzlepal.domains.canvas.infrastructure.persistence.mapper.CanvasAssetInfraMapper;
import com.drizzlepal.domains.canvas.infrastructure.persistence.mapper.CanvasInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 画布仓储实现单测。 */
class CanvasInfraRepositoryTest {

    private CanvasInfraMapper canvasMapper;

    private CanvasInfraRepository canvasRepository;

    private CanvasAssetInfraMapper assetMapper;

    private CanvasAssetInfraRepository assetRepository;

    @BeforeEach
    void setUp() {
        canvasMapper = mock(CanvasInfraMapper.class);
        assetMapper = mock(CanvasAssetInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("operator-1"));
        canvasRepository = new CanvasInfraRepository(canvasMapper, new CanvasInfraAssembler(), tokenContextProvider);
        assetRepository = new CanvasAssetInfraRepository(assetMapper, new CanvasAssetInfraAssembler(),
                tokenContextProvider);
    }

    @Test
    void canvasFindById_shouldMapPresentAndEmpty() {
        CanvasInfraDataObj dataObject = canvasDataObject();
        when(canvasMapper.selectActiveById("shared")).thenReturn(dataObject);

        TestIo.input("canvasId", "shared");
        Optional<CanvasDomainAggregate> found = canvasRepository.findById(new CanvasIdDomainValueObj("shared"));
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("{\"a\":1}", found.get().getSceneJson());
        when(canvasMapper.selectActiveById("missing")).thenReturn(null);
        assertTrue(canvasRepository.findById(new CanvasIdDomainValueObj("missing")).isEmpty());
    }

    @Test
    void canvasUpdate_shouldUseVersionConditionAndDetectConflict() {
        CanvasDomainAggregate canvas = canvas();
        when(canvasMapper.updateWithVersion(anyString(), anyString(), anyLong(), anyString(),
                any(LocalDateTime.class), anyLong())).thenReturn(1);
        when(canvasMapper.updateWithVersion(anyString(), anyString(), anyLong(), anyString(),
                any(LocalDateTime.class), anyLong())).thenReturn(1, 0);
        when(canvasMapper.selectActiveById("shared")).thenReturn(canvasDataObject());

        TestIo.input("expectedVersion", 2L);
        CanvasDomainAggregate updated = canvasRepository.update(canvas, 2L);
        TestIo.output("version", updated.getVersion());
        assertEquals(3L, updated.getVersion());
        assertEquals("operator-1", updated.getUpdatedBy());
        assertNotNull(updated.getUpdatedAt());
        CanvasVersionConflictExceptionDomainException ex = assertThrows(
                CanvasVersionConflictExceptionDomainException.class, () -> canvasRepository.update(canvas, 2L));
        assertEquals("画布版本冲突: shared，期望版本 2，当前版本 3", ex.getMessage());
        when(canvasMapper.selectActiveById("shared")).thenReturn(null);
        CanvasVersionConflictExceptionDomainException missing = assertThrows(
                CanvasVersionConflictExceptionDomainException.class, () -> canvasRepository.update(canvas, 2L));
        assertEquals("画布版本冲突: shared，期望版本 2，当前版本 0", missing.getMessage());
    }

    @Test
    void canvasUpdate_noOperator_shouldAllowNullOperator() {
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        CanvasInfraRepository repository = new CanvasInfraRepository(canvasMapper, new CanvasInfraAssembler(),
                tokenContextProvider);
        when(canvasMapper.updateWithVersion(anyString(), anyString(), anyLong(), any(),
                any(LocalDateTime.class), anyLong())).thenReturn(1);

        TestIo.input("operator", null);
        CanvasDomainAggregate updated = repository.update(canvas(), 2L);
        TestIo.output("updatedBy", updated.getUpdatedBy());
        assertNull(updated.getUpdatedBy());
    }

    @Test
    void assetSave_shouldInsertNewAndUpdateExisting() {
        CanvasAssetDomainValueObj asset = asset();
        when(assetMapper.selectById("asset-1")).thenReturn(null);
        CanvasAssetInfraDataObj existing = assetDataObject();
        existing.setCreatedBy("creator");
        when(assetMapper.selectById("asset-2")).thenReturn(existing);
        CanvasAssetInfraDataObj deleted = assetDataObject();
        deleted.setId("asset-3");
        deleted.setDeleted(true);
        when(assetMapper.selectById("asset-3")).thenReturn(deleted);

        TestIo.input("assetId", "asset-1");
        CanvasAssetDomainValueObj saved = assetRepository.save(asset);
        TestIo.output("savedId", saved.getId());
        assertEquals("asset-1", saved.getId());
        assertNotNull(saved.getCreatedAt());
        verify(assetMapper).insert(any(CanvasAssetInfraDataObj.class));

        assetRepository.save(new CanvasAssetDomainValueObj("asset-2", "k", "a.png", "image/png", 1L, null));
        assetRepository.save(new CanvasAssetDomainValueObj("asset-3", "k", "a.png", "image/png", 1L, null));
        verify(assetMapper, times(2)).updateById(any(CanvasAssetInfraDataObj.class));
    }

    @Test
    void assetFindById_shouldMapPresentAndEmpty() {
        CanvasAssetInfraDataObj dataObject = assetDataObject();
        when(assetMapper.selectActiveById("asset-1")).thenReturn(dataObject);

        TestIo.input("assetId", "asset-1");
        Optional<CanvasAssetDomainValueObj> found = assetRepository.findById("asset-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("key-1", found.get().getObjectKey());
        assertTrue(assetRepository.findById("missing").isEmpty());
    }

    @Test
    void assetSave_noOperator_shouldAllowNullOperator() {
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        CanvasAssetInfraRepository repository = new CanvasAssetInfraRepository(assetMapper,
                new CanvasAssetInfraAssembler(), tokenContextProvider);
        when(assetMapper.selectById("asset-1")).thenReturn(null);
        CanvasAssetInfraDataObj existing = assetDataObject();
        existing.setCreatedBy("creator");
        when(assetMapper.selectById("asset-9")).thenReturn(existing);

        TestIo.input("operator", null);
        repository.save(asset());
        repository.save(new CanvasAssetDomainValueObj("asset-9", "k", "a.png", "image/png", 1L, null));
        TestIo.output("saved", true);
        verify(assetMapper).insert(any(CanvasAssetInfraDataObj.class));
    }

    private CanvasDomainAggregate canvas() {
        return new CanvasDomainAggregate(new CanvasIdDomainValueObj("shared"), "{\"a\":1}", 3L);
    }

    private CanvasInfraDataObj canvasDataObject() {
        CanvasInfraDataObj dataObject = new CanvasInfraDataObj();
        dataObject.setId("shared");
        dataObject.setSceneJson("{\"a\":1}");
        dataObject.setVersion(3L);
        dataObject.setDeleted(false);
        return dataObject;
    }

    private CanvasAssetDomainValueObj asset() {
        return new CanvasAssetDomainValueObj("asset-1", "key-1", "a.png", "image/png", 10L, null);
    }

    private CanvasAssetInfraDataObj assetDataObject() {
        CanvasAssetInfraDataObj dataObject = new CanvasAssetInfraDataObj();
        dataObject.setId("asset-1");
        dataObject.setObjectKey("key-1");
        dataObject.setFileName("a.png");
        dataObject.setMimeType("image/png");
        dataObject.setSizeBytes(10L);
        dataObject.setDeleted(false);
        return dataObject;
    }

}
