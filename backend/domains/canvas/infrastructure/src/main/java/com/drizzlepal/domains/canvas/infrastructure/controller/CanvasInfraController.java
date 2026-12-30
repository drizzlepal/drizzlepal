package com.drizzlepal.domains.canvas.infrastructure.controller;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.domains.canvas.application.dto.CanvasAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetViewStreamAppDto;
import com.drizzlepal.domains.canvas.application.dto.UpdateCanvasAppDto;
import com.drizzlepal.domains.canvas.application.service.CanvasAppService;
import com.drizzlepal.domains.canvas.infrastructure.controller.request.CanvasSaveInfraRequest;
import com.drizzlepal.domains.canvas.infrastructure.controller.response.CanvasAssetInfraResult;
import com.drizzlepal.domains.canvas.infrastructure.controller.response.CanvasInfraResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 共享无限画布公开 HTTP 控制器：任何用户均可查看与写入。 */
@Tag(name = "无限画布")
@RestController
@RequestMapping("/api/canvases")
public class CanvasInfraController implements InfrastructureController {

    /** 画布应用服务。 */
    private final CanvasAppService canvasService;

    /**
     * 构造画布控制器。
     *
     * @param canvasService 画布应用服务
     */
    public CanvasInfraController(CanvasAppService canvasService) {
        this.canvasService = canvasService;
    }

    /**
     * 查看共享画布内容。
     *
     * @return 画布内容
     */
    @Operation(summary = "查看共享画布内容")
    @TraceLog
    @GetMapping("/shared")
    public ResponseEntity<CanvasInfraResult> get() {
        return ResponseEntity.ok(toCanvasResult(canvasService.get()));
    }

    /**
     * 写入共享画布内容。
     *
     * @param request 写入请求
     * @return 写入后的画布内容
     */
    @Operation(summary = "写入共享画布内容")
    @TraceLog
    @PutMapping("/shared")
    public ResponseEntity<CanvasInfraResult> save(@Valid @RequestBody CanvasSaveInfraRequest request) {
        UpdateCanvasAppDto command = new UpdateCanvasAppDto(request.getSceneJson(), request.getExpectedVersion());
        return ResponseEntity.ok(toCanvasResult(canvasService.save(command)));
    }

    /**
     * 上传画布图片资产。
     *
     * @param file 图片文件
     * @return 资产信息
     */
    @Operation(summary = "上传画布图片资产")
    @TraceLog
    @PostMapping("/assets")
    public ResponseEntity<CanvasAssetInfraResult> uploadAsset(@RequestPart("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            CanvasAssetAppDto asset = canvasService.uploadAsset(file.getOriginalFilename(), file.getContentType(),
                    file.getSize(), inputStream);
            return ResponseEntity.ok(toAssetResult(asset));
        } catch (IOException e) {
            throw new RuntimeException("读取上传画布图片失败", e);
        }
    }

    /**
     * 读取画布图片资产原始字节。
     *
     * @param assetId 资产 ID
     * @return 图片字节流
     */
    @Operation(summary = "读取画布图片资产")
    @TraceLog
    @GetMapping("/assets/{assetId}/raw")
    public ResponseEntity<byte[]> readAsset(@PathVariable String assetId) {
        CanvasAssetViewStreamAppDto stream = canvasService.openAsset(assetId);
        try (InputStream inputStream = stream.getInputStream()) {
            byte[] data = inputStream.readAllBytes();
            String fileName = stream.getFileName().replace("\"", "'");
            return ResponseEntity.ok().contentType(MediaType.parseMediaType(stream.getMimeType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"")
                    .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(stream.getSizeBytes())).body(data);
        } catch (IOException e) {
            throw new RuntimeException("读取画布图片失败 assetId=" + assetId, e);
        }
    }

    private CanvasInfraResult toCanvasResult(CanvasAppDto dto) {
        return new CanvasInfraResult(dto.getId(), dto.getSceneJson(), dto.getVersion(), dto.getCreatedAt(),
                dto.getUpdatedAt());
    }

    private CanvasAssetInfraResult toAssetResult(CanvasAssetAppDto dto) {
        return new CanvasAssetInfraResult(dto.getId(), dto.getFileName(), dto.getMimeType(), dto.getSizeBytes(),
                dto.getUrl());
    }

}
