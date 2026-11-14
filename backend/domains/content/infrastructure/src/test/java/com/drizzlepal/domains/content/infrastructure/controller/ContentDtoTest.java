package com.drizzlepal.domains.content.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.infrastructure.controller.request.ContentUpdateInfraRequest;
import com.drizzlepal.domains.content.infrastructure.controller.response.AttachmentInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentHighlightInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentPageInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentTagInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentTagTreeInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.RevisionInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ShareInfraResult;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 控制器响应/请求 DTO 单元测试：覆盖 ContentUpdateInfraRequest、ContentPageInfraResult、
 * RevisionInfraResult 等未被现有测试触及的 DTO 类与访问器。
 */
class ContentDtoTest {

    @Test
    void contentUpdateInfraRequest_shouldGetSetAllFields() {
        ContentUpdateInfraRequest request = new ContentUpdateInfraRequest();
        TestIo.input("type", "ARTICLE");
        request.setType(ContentTypeDomainEnum.ARTICLE);
        TestIo.output("type", request.getType());
        assertEquals(ContentTypeDomainEnum.ARTICLE, request.getType());

        TestIo.input("title", "标题");
        request.setTitle("标题");
        TestIo.output("title", request.getTitle());
        assertEquals("标题", request.getTitle());

        TestIo.input("summary", "摘要");
        request.setSummary("摘要");
        TestIo.output("summary", request.getSummary());
        assertEquals("摘要", request.getSummary());

        TestIo.input("bodyFormat", "MARKDOWN");
        request.setBodyFormat("MARKDOWN");
        TestIo.output("bodyFormat", request.getBodyFormat());
        assertEquals("MARKDOWN", request.getBodyFormat());

        TestIo.input("body", "正文");
        request.setBody("正文");
        TestIo.output("body", request.getBody());
        assertEquals("正文", request.getBody());

        TestIo.input("visibility", "PUBLIC");
        request.setVisibility(VisibilityDomainEnum.PUBLIC);
        TestIo.output("visibility", request.getVisibility());
        assertEquals(VisibilityDomainEnum.PUBLIC, request.getVisibility());

        TestIo.input("coverObjectKey", "cover-key");
        request.setCoverObjectKey("cover-key");
        TestIo.output("coverObjectKey", request.getCoverObjectKey());
        assertEquals("cover-key", request.getCoverObjectKey());

        TestIo.input("tagIds", "[tag-1, tag-2]");
        request.setTagIds(List.of("tag-1", "tag-2"));
        TestIo.output("tagIds", request.getTagIds());
        assertEquals(List.of("tag-1", "tag-2"), request.getTagIds());

        TestIo.input("changeNote", "修订说明");
        request.setChangeNote("修订说明");
        TestIo.output("changeNote", request.getChangeNote());
        assertEquals("修订说明", request.getChangeNote());
    }

    @Test
    void revisionInfraResult_shouldGetAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 11, 10, 0);
        RevisionInfraResult result = new RevisionInfraResult(1, "标题", "摘要", "正文", "变更说明",
                "user-1", createdAt);

        TestIo.input("revNo", 1);
        TestIo.output("revNo", result.getRevNo());
        assertEquals(1, result.getRevNo());

        TestIo.input("title", "标题");
        TestIo.output("title", result.getTitle());
        assertEquals("标题", result.getTitle());

        TestIo.input("summary", "摘要");
        TestIo.output("summary", result.getSummary());
        assertEquals("摘要", result.getSummary());

        TestIo.input("body", "正文");
        TestIo.output("body", result.getBody());
        assertEquals("正文", result.getBody());

        TestIo.input("changeNote", "变更说明");
        TestIo.output("changeNote", result.getChangeNote());
        assertEquals("变更说明", result.getChangeNote());

        TestIo.input("updatedBy", "user-1");
        TestIo.output("updatedBy", result.getUpdatedBy());
        assertEquals("user-1", result.getUpdatedBy());

        TestIo.input("createdAt", createdAt);
        TestIo.output("createdAt", result.getCreatedAt());
        assertEquals(createdAt, result.getCreatedAt());
    }

    @Test
    void contentPageInfraResult_shouldGetAllFields() {
        ContentInfraResult content = new ContentInfraResult("content-1", "user-1", null, "ARTICLE",
                "标题", "摘要", "MARKDOWN", "正文", "PUBLISHED", "PUBLIC", null, 0,
                List.of(), List.of(), null, "user-1", "user-1",
                LocalDateTime.of(2026, 8, 11, 10, 0), LocalDateTime.of(2026, 8, 11, 11, 0));

        ContentPageInfraResult page = new ContentPageInfraResult(List.of(content), 42, 2, 10);

        TestIo.input("total", 42);
        TestIo.output("total", page.getTotal());
        assertEquals(42, page.getTotal());

        TestIo.input("page", 2);
        TestIo.output("page", page.getPage());
        assertEquals(2, page.getPage());

        TestIo.input("size", 10);
        TestIo.output("size", page.getSize());
        assertEquals(10, page.getSize());

        TestIo.input("recordsSize", 1);
        TestIo.output("recordsSize", page.getRecords().size());
        assertEquals(1, page.getRecords().size());
        assertSame(content, page.getRecords().get(0));
    }

    @Test
    void shareInfraResult_shouldGetAllFields() {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 8, 18, 20, 0);
        ShareInfraResult result = new ShareInfraResult("token-1", "content-1", expiresAt, "/api/public/share/token-1");

        TestIo.input("token", "token-1");
        TestIo.output("token", result.getToken());
        assertEquals("token-1", result.getToken());

        TestIo.input("contentId", "content-1");
        TestIo.output("contentId", result.getContentId());
        assertEquals("content-1", result.getContentId());

        TestIo.input("expiresAt", expiresAt);
        TestIo.output("expiresAt", result.getExpiresAt());
        assertEquals(expiresAt, result.getExpiresAt());

        TestIo.input("shareUrl", "/api/public/share/token-1");
        TestIo.output("shareUrl", result.getShareUrl());
        assertEquals("/api/public/share/token-1", result.getShareUrl());
    }

    @Test
    void attachmentInfraResult_shouldGetAllFieldsIncludingNulls() {
        AttachmentInfraResult result = new AttachmentInfraResult("att-1", "content-1", "demo.txt",
                "text/plain", 4L, "OTHER", "https://storage.local/demo.txt");

        TestIo.input("id", "att-1");
        TestIo.output("id", result.getId());
        assertEquals("att-1", result.getId());

        TestIo.input("fileName", "demo.txt");
        TestIo.output("fileName", result.getFileName());
        assertEquals("demo.txt", result.getFileName());

        TestIo.input("archived", false);
        TestIo.output("archived", result.getArchived());
        assertEquals(Boolean.FALSE, result.getArchived());

        TestIo.output("archivedAt", result.getArchivedAt());
        assertNull(result.getArchivedAt());

        TestIo.output("contentTitle", result.getContentTitle());
        assertNull(result.getContentTitle());
    }

    @Test
    void contentHighlightInfraResult_shouldGetAllFields() {
        ContentHighlightInfraResult result = new ContentHighlightInfraResult(
                "<em>标题</em>", "<em>摘要</em>", "<em>正文</em>", "<em>附件文本</em>");

        TestIo.input("title", "<em>标题</em>");
        TestIo.output("title", result.getTitle());
        assertEquals("<em>标题</em>", result.getTitle());

        TestIo.input("summary", "<em>摘要</em>");
        TestIo.output("summary", result.getSummary());
        assertEquals("<em>摘要</em>", result.getSummary());

        TestIo.input("body", "<em>正文</em>");
        TestIo.output("body", result.getBody());
        assertEquals("<em>正文</em>", result.getBody());

        TestIo.input("attachmentText", "<em>附件文本</em>");
        TestIo.output("attachmentText", result.getAttachmentText());
        assertEquals("<em>附件文本</em>", result.getAttachmentText());
    }

    @Test
    void contentTagInfraResult_shouldHandleNullCategoryIds() {
        TestIo.input("categoryIds", "null");
        ContentTagInfraResult result = new ContentTagInfraResult("tag-1", "工作", null, "#ff0000", "描述");
        TestIo.output("categoryIds", result.getCategoryIds());
        assertNotNull(result.getCategoryIds());
        assertTrue(result.getCategoryIds().isEmpty());

        TestIo.input("categoryIds", "[cat-1]");
        result = new ContentTagInfraResult("tag-1", "工作", List.of("cat-1"), "#ff0000", "描述");
        TestIo.output("categoryIds2", result.getCategoryIds());
        assertEquals(List.of("cat-1"), result.getCategoryIds());
    }

    @Test
    void contentTagTreeInfraResult_shouldGetAllFields() {
        ContentTagTreeInfraResult child = new ContentTagTreeInfraResult("cat-child", "子类", "cat-1", 2, "子描述",
                List.of(), List.of());
        ContentTagTreeInfraResult result = new ContentTagTreeInfraResult("cat-1", "类别", null, 1, "描述",
                List.of(child), List.of());

        TestIo.input("id", "cat-1");
        TestIo.output("id", result.getId());
        assertEquals("cat-1", result.getId());

        TestIo.input("sort", 1);
        TestIo.output("sort", result.getSort());
        assertEquals(1, result.getSort());

        TestIo.output("childrenSize", result.getChildren().size());
        assertEquals(1, result.getChildren().size());
        assertSame(child, result.getChildren().get(0));

        TestIo.output("tagsSize", result.getTags().size());
        assertTrue(result.getTags().isEmpty());
    }

    @Test
    void contentInfraResult_shouldGetAllFields() {
        LocalDateTime now = LocalDateTime.of(2026, 8, 11, 10, 0);
        ContentInfraResult result = new ContentInfraResult("content-1", "user-1", "作者", "ARTICLE",
                "标题", "摘要", "MARKDOWN", "正文", "PUBLISHED", "PUBLIC", "cover-key", 5,
                List.of(), List.of(), null, "user-1", "user-1", now, now);

        TestIo.input("id", "content-1");
        TestIo.output("id", result.getId());
        assertEquals("content-1", result.getId());

        TestIo.input("heatScore", 5);
        TestIo.output("heatScore", result.getHeatScore());
        assertEquals(Integer.valueOf(5), result.getHeatScore());

        TestIo.input("authorName", "作者");
        TestIo.output("authorName", result.getAuthorName());
        assertEquals("作者", result.getAuthorName());

        TestIo.output("tags", result.getTags());
        assertTrue(result.getTags().isEmpty());

        TestIo.output("attachments", result.getAttachments());
        assertTrue(result.getAttachments().isEmpty());

        TestIo.output("highlight", result.getHighlight());
        assertNull(result.getHighlight());
    }
}
