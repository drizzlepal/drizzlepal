package com.drizzlepal.domains.resume.infrastructure.controller;

import java.io.InputStream;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.resume.application.dto.ResumeAttachmentAppDto;
import com.drizzlepal.domains.resume.application.service.ResumeAppService;
import com.drizzlepal.domains.resume.infrastructure.controller.response.ResumeAttachmentInfraResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@Tag(name = "简历附件管理")
@RestController
@RequestMapping("/api/admin/resumes/{resumeId}/attachments")
public class AdminResumeAttachmentInfraController implements InfrastructureController {

    /** 简历应用服务。 */
    private final ResumeAppService resumeAppService;
    /** 令牌上下文提供器（取当前登录人）。 */
    private final TokenContextProvider tokenContextProvider;

    /** 注入应用服务与令牌上下文。 */
    public AdminResumeAttachmentInfraController(ResumeAppService resumeAppService,
            TokenContextProvider tokenContextProvider) {
        this.resumeAppService = resumeAppService;
        this.tokenContextProvider = tokenContextProvider;
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow();
    }

    /**
     * 上传简历附件（支持 PDF/Word，Word 自动转 PDF）。
     */
    @Operation(summary = "上传简历附件")
    @TraceLog
    @PostMapping(consumes = "multipart/form-data")
    @RequirePermission("api.admin.resumes.attachment.manage")
    public ResponseEntity<ResumeAttachmentInfraResult> uploadAttachment(@PathVariable String resumeId,
            @RequestParam("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            ResumeAttachmentAppDto result = resumeAppService.uploadAttachment(resumeId, currentUserId(),
                    file.getOriginalFilename(), file.getContentType(), file.getSize(), inputStream);
            return ResponseEntity.ok(toResult(result));
        } catch (IOException e) {
            throw new RuntimeException("上传附件失败", e);
        }
    }

    /**
     * 获取简历附件列表。
     */
    @Operation(summary = "获取简历附件列表")
    @TraceLog
    @GetMapping
    @RequirePermission("api.admin.resumes.attachment.manage")
    public ResponseEntity<List<ResumeAttachmentInfraResult>> listAttachments(@PathVariable String resumeId) {
        String ownerId = currentUserId();
        List<ResumeAttachmentAppDto> attachments = resumeAppService.listAttachments(resumeId, ownerId);
        return ResponseEntity.ok(attachments.stream().map(this::toResult).collect(java.util.stream.Collectors.toList()));
    }

    /**
     * 获取附件访问直链（后端代理路径）。
     */
    @Operation(summary = "获取附件访问直链")
    @TraceLog
    @GetMapping("/{attachmentId}/url")
    @RequirePermission("api.admin.resumes.attachment.manage")
    public ResponseEntity<ResumeAttachmentInfraResult> getAttachmentUrl(@PathVariable String resumeId,
            @PathVariable String attachmentId) {
        String url = resumeAppService.getAttachmentUrl(resumeId, attachmentId, currentUserId());
        return ResponseEntity.ok(new ResumeAttachmentInfraResult(attachmentId, resumeId, null, null, 0, null, url));
    }

    /**
     * 读取附件文件（站内图片等静态资源口径，后端代理对象存储）。
     */
    @Operation(summary = "读取附件文件")
    @TraceLog
    @GetMapping(value = "/{attachmentId}/raw", produces = "application/octet-stream")
    @RequirePermission("api.admin.resumes.attachment.manage")
    public void readAttachment(@PathVariable String resumeId, @PathVariable String attachmentId,
            HttpServletResponse response) {
        String url = resumeAppService.getAttachmentUrl(resumeId, attachmentId, currentUserId());
        // 这里简化处理，实际应通过 objectStoragePort.getObject 读取流
        // 暂时重定向到预签名 URL（需实现完整代理逻辑）
        response.setHeader("Location", url);
        response.setStatus(HttpServletResponse.SC_FOUND);
    }

    /**
     * 删除简历附件。
     */
    @Operation(summary = "删除简历附件")
    @TraceLog
    @DeleteMapping("/{attachmentId}")
    @RequirePermission("api.admin.resumes.attachment.manage")
    public ResponseEntity<Void> deleteAttachment(@PathVariable String resumeId,
            @PathVariable String attachmentId) {
        resumeAppService.deleteAttachment(resumeId, attachmentId, currentUserId());
        return ResponseEntity.noContent().build();
    }

    private ResumeAttachmentInfraResult toResult(ResumeAttachmentAppDto dto) {
        return new ResumeAttachmentInfraResult(
                dto.getId(), dto.getResumeId(), dto.getFileName(), dto.getMimeType(),
                dto.getSizeBytes(), dto.getKind(), dto.getCreatedAt());
    }

}