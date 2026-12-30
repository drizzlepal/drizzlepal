package com.drizzlepal.domains.canvas.application.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.canvas.application.dto.CanvasAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetViewStreamAppDto;
import com.drizzlepal.domains.canvas.application.dto.UpdateCanvasAppDto;
import com.drizzlepal.domains.canvas.application.support.FakeCanvasStorage;
import com.drizzlepal.domains.canvas.application.support.InMemoryCanvasRepositories.InMemoryCanvasAssetRepository;
import com.drizzlepal.domains.canvas.application.support.InMemoryCanvasRepositories.InMemoryCanvasRepository;
import com.drizzlepal.domains.canvas.domain.exception.CanvasAssetInvalidExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.exception.CanvasAssetNotFoundExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.exception.CanvasNotFoundExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.exception.CanvasVersionConflictExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.model.aggregate.CanvasDomainAggregate;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** 共享画布应用服务单测：内容查看/写入、图片上传与读取。 */
class CanvasAppServiceImplTest {

    private InMemoryCanvasRepository canvasRepository;

    private InMemoryCanvasAssetRepository assetRepository;

    private FakeCanvasStorage storage;

    private CanvasAppService service;

    @BeforeEach
    void setUp() {
        canvasRepository = new InMemoryCanvasRepository();
        canvasRepository.putShared(new CanvasDomainAggregate(new CanvasIdDomainValueObj("shared"), "{}", 1L));
        assetRepository = new InMemoryCanvasAssetRepository();
        storage = new FakeCanvasStorage();
        service = new CanvasAppServiceImpl(canvasRepository, assetRepository, storage, mock(DomainLogger.class));
    }

    @Test
    void get_shouldReturnSharedCanvasContent() {
        CanvasAppDto result = service.get();

        TestIo.input("canvasId", "shared");
        TestIo.output("version", result.getVersion());
        assertEquals("shared", result.getId());
        assertEquals("{}", result.getSceneJson());
        assertEquals(1L, result.getVersion());
        assertNotNull(result.getCreatedAt());
        assertNotNull(result.getUpdatedAt());
    }

    @Test
    void get_missingSharedCanvas_shouldThrowNotFound() {
        InMemoryCanvasRepository empty = new InMemoryCanvasRepository();
        CanvasAppService emptyService = new CanvasAppServiceImpl(empty, assetRepository, storage,
                mock(DomainLogger.class));

        TestIo.input("canvasId", "shared");
        CanvasNotFoundExceptionDomainException ex = assertThrows(CanvasNotFoundExceptionDomainException.class,
                emptyService::get);
        TestIo.output("message", ex.getMessage());
        assertEquals("画布不存在: shared", ex.getMessage());
    }

    @Test
    void save_shouldUpdateContentAndVersionOrThrowConflict() {
        CanvasAppDto saved = service.save(new UpdateCanvasAppDto("{\"items\":[{\"kind\":\"text\"}]}", 1L));

        TestIo.input("expectedVersion", 1L);
        TestIo.output("version", saved.getVersion());
        assertEquals("{\"items\":[{\"kind\":\"text\"}]}", saved.getSceneJson());
        assertEquals(2L, saved.getVersion());
        assertEquals("{\"items\":[{\"kind\":\"text\"}]}", service.get().getSceneJson());
        assertThrows(CanvasVersionConflictExceptionDomainException.class,
                () -> service.save(new UpdateCanvasAppDto("{\"stale\":true}", 1L)));
        assertEquals(2L, service.get().getVersion());
    }

    @Test
    void save_missingSharedCanvas_shouldThrowNotFound() {
        InMemoryCanvasRepository empty = new InMemoryCanvasRepository();
        CanvasAppService emptyService = new CanvasAppServiceImpl(empty, assetRepository, storage,
                mock(DomainLogger.class));

        TestIo.input("expectedVersion", 1L);
        assertThrows(CanvasNotFoundExceptionDomainException.class,
                () -> emptyService.save(new UpdateCanvasAppDto("{}", 1L)));
        TestIo.output("stored", 0);
        assertEquals(0, empty.size());
    }

    @Test
    void uploadAsset_shouldStoreObjectAndReturnProxyUrl() {
        byte[] bytes = "png-bytes".getBytes(StandardCharsets.UTF_8);

        CanvasAssetAppDto asset = service.uploadAsset("photo.PNG", "image/png", bytes.length,
                new ByteArrayInputStream(bytes));

        TestIo.input("fileName", "photo.PNG");
        TestIo.output("url", asset.getUrl());
        assertNotNull(asset.getId());
        assertEquals("photo.PNG", asset.getFileName());
        assertEquals("image/png", asset.getMimeType());
        assertEquals(bytes.length, asset.getSizeBytes());
        assertEquals("/api/canvases/assets/" + asset.getId() + "/raw", asset.getUrl());
        assertTrue(storage.keys().stream().anyMatch(key -> key.endsWith(".png")));
    }

    @Test
    void uploadAsset_withoutExtensionOrInvalidExtension_shouldStoreWithoutExtension() {
        byte[] bytes = new byte[] { 1 };

        CanvasAssetAppDto noExt = service.uploadAsset("image", "image/png", 1L, new ByteArrayInputStream(bytes));
        CanvasAssetAppDto badExt = service.uploadAsset("photo.png!", "image/png", 1L,
                new ByteArrayInputStream(bytes));
        CanvasAssetAppDto dotOnly = service.uploadAsset(".png", "image/png", 1L, new ByteArrayInputStream(bytes));
        CanvasAssetAppDto tooLongExt = service.uploadAsset("photo.abcdefghijk", "image/png", 1L,
                new ByteArrayInputStream(bytes));

        TestIo.input("names", "image,photo.png!,.png,photo.abcdefghijk");
        TestIo.output("storedKeys", storage.keys());
        assertNotNull(noExt.getId());
        assertNotNull(badExt.getId());
        assertNotNull(dotOnly.getId());
        assertNotNull(tooLongExt.getId());
        assertTrue(storage.keys().stream().noneMatch(key -> key.contains("photo.png!")));
        assertTrue(storage.keys().stream().filter(key -> key.endsWith("/" + noExt.getId())).count() == 1);
    }

    @Test
    void uploadAsset_invalidInputs_shouldThrow() {
        InputStream empty = new ByteArrayInputStream(new byte[] { 1 });

        TestIo.input("fileName", " ");
        assertThrows(CanvasAssetInvalidExceptionDomainException.class,
                () -> service.uploadAsset(" ", "image/png", 1L, empty));
        assertThrows(CanvasAssetInvalidExceptionDomainException.class,
                () -> service.uploadAsset(null, "image/png", 1L, empty));
        assertThrows(CanvasAssetInvalidExceptionDomainException.class,
                () -> service.uploadAsset("a.png", "text/plain", 1L, empty));
        assertThrows(CanvasAssetInvalidExceptionDomainException.class,
                () -> service.uploadAsset("a.png", null, 1L, empty));
        assertThrows(CanvasAssetInvalidExceptionDomainException.class,
                () -> service.uploadAsset("a.png", "image/png", 0L, empty));
        assertThrows(CanvasAssetInvalidExceptionDomainException.class,
                () -> service.uploadAsset("a.png", "image/png", 20L * 1024 * 1024 + 1, empty));
    }

    @Test
    void openAsset_shouldStreamAssetOrThrowNotFound() {
        byte[] bytes = "hello-image".getBytes(StandardCharsets.UTF_8);
        CanvasAssetAppDto asset = service.uploadAsset("a.png", "image/png", bytes.length,
                new ByteArrayInputStream(bytes));

        TestIo.input("assetId", asset.getId());
        CanvasAssetViewStreamAppDto stream = service.openAsset(asset.getId());
        byte[] read = readAll(stream.getInputStream());
        TestIo.output("bytes", new String(read, StandardCharsets.UTF_8));
        assertEquals("image/png", stream.getMimeType());
        assertEquals("a.png", stream.getFileName());
        assertEquals(bytes.length, stream.getSizeBytes());
        assertEquals("hello-image", new String(read, StandardCharsets.UTF_8));
        assertThrows(CanvasAssetNotFoundExceptionDomainException.class, () -> service.openAsset("missing-asset"));
    }

    private byte[] readAll(InputStream inputStream) {
        try {
            return inputStream.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

}
