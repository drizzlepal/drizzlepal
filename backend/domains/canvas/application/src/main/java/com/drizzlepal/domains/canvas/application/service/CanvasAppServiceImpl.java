package com.drizzlepal.domains.canvas.application.service;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import com.drizzlepal.domains.canvas.application.dto.CanvasAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetViewStreamAppDto;
import com.drizzlepal.domains.canvas.application.dto.UpdateCanvasAppDto;
import com.drizzlepal.domains.canvas.domain.exception.CanvasAssetInvalidExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.exception.CanvasAssetNotFoundExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.exception.CanvasNotFoundExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.model.aggregate.CanvasDomainAggregate;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasAssetDomainValueObj;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;
import com.drizzlepal.domains.canvas.domain.port.CanvasStoragePortDomainPort;
import com.drizzlepal.domains.canvas.domain.repository.CanvasAssetRepositoryDomainRepository;
import com.drizzlepal.domains.canvas.domain.repository.CanvasRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

/** 共享画布应用服务实现。 */
public class CanvasAppServiceImpl implements CanvasAppService {

    /** 单张图片资产最大字节数（20 MB）。 */
    private static final long MAX_ASSET_BYTES = 20L * 1024 * 1024;

    /** 画布仓储。 */
    private final CanvasRepositoryDomainRepository canvasRepository;

    /** 画布资产仓储。 */
    private final CanvasAssetRepositoryDomainRepository assetRepository;

    /** 画布对象存储端口。 */
    private final CanvasStoragePortDomainPort storagePort;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /**
     * 构造共享画布应用服务。
     *
     * @param canvasRepository 画布仓储
     * @param assetRepository  画布资产仓储
     * @param storagePort      画布对象存储端口
     * @param domainLogger     领域日志
     */
    public CanvasAppServiceImpl(CanvasRepositoryDomainRepository canvasRepository,
            CanvasAssetRepositoryDomainRepository assetRepository, CanvasStoragePortDomainPort storagePort,
            DomainLogger domainLogger) {
        this.canvasRepository = canvasRepository;
        this.assetRepository = assetRepository;
        this.storagePort = storagePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public CanvasAppDto get() {
        return toCanvasAppDto(requireSharedCanvas());
    }

    @Override
    public CanvasAppDto save(UpdateCanvasAppDto command) {
        long start = System.currentTimeMillis();
        CanvasDomainAggregate canvas = requireSharedCanvas();
        canvas.updateScene(command.getSceneJson(), command.getExpectedVersion());
        canvas = canvasRepository.update(canvas, command.getExpectedVersion());
        domainLogger.trace(start, "写入共享画布",
                Map.of("canvasId", canvas.getId().getValue(), "version", canvas.getVersion()));
        return toCanvasAppDto(canvas);
    }

    @Override
    public CanvasAssetAppDto uploadAsset(String fileName, String contentType, long sizeBytes,
            InputStream inputStream) {
        long start = System.currentTimeMillis();
        validateAsset(fileName, contentType, sizeBytes);
        String assetId = UUID.randomUUID().toString();
        String objectKey = "canvas/" + CanvasDomainAggregate.SHARED_ID + "/" + assetId + extension(fileName);
        storagePort.putObject(objectKey, inputStream, sizeBytes, contentType);
        CanvasAssetDomainValueObj asset = new CanvasAssetDomainValueObj(assetId, objectKey, fileName, contentType,
                sizeBytes, LocalDateTime.now());
        asset = assetRepository.save(asset);
        domainLogger.trace(start, "上传共享画布图片",
                Map.of("assetId", asset.getId(), "sizeBytes", sizeBytes));
        return toAssetAppDto(asset);
    }

    @Override
    public CanvasAssetViewStreamAppDto openAsset(String assetId) {
        CanvasAssetDomainValueObj asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new CanvasAssetNotFoundExceptionDomainException(assetId));
        InputStream inputStream = storagePort.getObject(asset.getObjectKey());
        return new CanvasAssetViewStreamAppDto(inputStream, asset.getMimeType(), asset.getFileName(),
                asset.getSizeBytes());
    }

    private CanvasDomainAggregate requireSharedCanvas() {
        CanvasIdDomainValueObj id = new CanvasIdDomainValueObj(CanvasDomainAggregate.SHARED_ID);
        return canvasRepository.findById(id)
                .orElseThrow(() -> new CanvasNotFoundExceptionDomainException(id.getValue()));
    }

    private void validateAsset(String fileName, String contentType, long sizeBytes) {
        if (fileName == null || fileName.isBlank()) {
            throw new CanvasAssetInvalidExceptionDomainException("文件名不能为空");
        }
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new CanvasAssetInvalidExceptionDomainException("仅支持上传图片文件");
        }
        if (sizeBytes <= 0 || sizeBytes > MAX_ASSET_BYTES) {
            throw new CanvasAssetInvalidExceptionDomainException("图片大小必须在 1 字节到 20MB 之间");
        }
    }

    private String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return "";
        }
        String ext = fileName.substring(dot);
        return ext.matches("\\.[A-Za-z0-9]{1,10}") ? ext.toLowerCase() : "";
    }

    private CanvasAssetAppDto toAssetAppDto(CanvasAssetDomainValueObj asset) {
        return new CanvasAssetAppDto(asset.getId(), asset.getFileName(), asset.getMimeType(), asset.getSizeBytes(),
                storagePort.buildAssetProxyUrl(asset.getId()));
    }

    private CanvasAppDto toCanvasAppDto(CanvasDomainAggregate canvas) {
        return new CanvasAppDto(canvas.getId().getValue(), canvas.getSceneJson(), canvas.getVersion(),
                canvas.getCreatedAt(), canvas.getUpdatedAt());
    }

}
