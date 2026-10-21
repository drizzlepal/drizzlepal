package com.drizzlepal.domains.content.infrastructure.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.content.application.ContentService;
import com.drizzlepal.domains.content.application.result.AttachmentResult;
import com.drizzlepal.domains.content.application.result.ContentResult;
import com.drizzlepal.domains.content.infrastructure.controller.dto.AttachmentResponse;
import com.drizzlepal.domains.content.infrastructure.controller.dto.ContentHighlightResponse;
import com.drizzlepal.domains.content.infrastructure.controller.dto.ContentResponse;
import com.drizzlepal.domains.content.infrastructure.controller.dto.ContentTagResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;

@Tag(name = "公开分享")
@RestController
@RequestMapping("/api/public/share")
public class PublicShareController extends AbstractInfrastructureController {

    private final ContentService contentService;

    public PublicShareController(ContentService contentService) {
        this.contentService = contentService;
    }

    @Operation(summary = "通过分享链接访问已发布公开内容")
    @GetMapping("/{token}")
    public ResponseEntity<ContentResponse> getSharedContent(@PathVariable String token) {
        LogUtils.interfaceLog("接口调用 GET /api/public/share/{token} getSharedContent token={}", token);
        return ResponseEntity.ok(toContentResponse(contentService.getSharedContent(token)));
    }

    private ContentResponse toContentResponse(ContentResult result) {
        List<ContentTagResponse> tags = result.getTags().stream().map(tag -> new ContentTagResponse(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        List<AttachmentResponse> attachments = result.getAttachments().stream().map(this::toAttachmentResponse)
                .toList();
        ContentHighlightResponse highlight = result.getHighlight() == null
                ? null
                : new ContentHighlightResponse(result.getHighlight().getTitle(), result.getHighlight().getSummary(),
                        result.getHighlight().getBody(), result.getHighlight().getAttachmentText());
        return new ContentResponse(result.getId(), result.getOwnerId(), result.getAuthorName(), result.getType(),
                result.getTitle(), result.getSummary(), result.getBodyFormat(), result.getBody(), result.getStatus(),
                result.getVisibility(), result.getCoverObjectKey(), result.getHeatScore(), tags, attachments, highlight,
                result.getCreatedBy(), result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt());
    }

    private AttachmentResponse toAttachmentResponse(AttachmentResult result) {
        return new AttachmentResponse(result.getId(), result.getContentId(), result.getFileName(), result.getMimeType(),
                result.getSizeBytes(), result.getKind(), result.getUrl());
    }

}
