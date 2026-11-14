package com.drizzlepal.domains.content.infrastructure.controller;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.ByteArrayHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.application.dto.AttachmentAppDto;
import com.drizzlepal.domains.content.application.dto.AttachmentViewStreamAppDto;
import com.drizzlepal.domains.content.application.dto.ContentAppDto;
import com.drizzlepal.domains.content.application.dto.CreateContentAppDto;
import com.drizzlepal.domains.content.application.dto.RevisionAppDto;
import com.drizzlepal.domains.content.application.dto.ShareAppDto;
import com.drizzlepal.domains.content.application.dto.UpdateContentAppDto;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ContentInfraController 扩展单元测试：覆盖现有 ContentControllerTest 未触及的
 * update/findById/delete/publish/unpublish/archive/unarchive/附件全流程/修订/重建索引/
 * 管理端附件分页与清理等端点与私有转换方法。
 */
class ContentControllerExtendedTest {

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private ContentAppService contentService;

    private TokenContextProvider tokenContextProvider;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        contentService = mock(ContentAppService.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ContentInfraController(contentService, tokenContextProvider),
                        new AdminContentAttachmentInfraController(contentService, tokenContextProvider))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper),
                        new ByteArrayHttpMessageConverter())
                .build();
    }

    private ContentAppDto contentResult(String id, String title) {
        return new ContentAppDto(id, "user-1", "ARTICLE", title, "摘要", "MARKDOWN", "正文", "PUBLISHED", "PUBLIC", null, 0,
                List.of(new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", null)), List.of(), null,
                "user-1", "user-1", LocalDateTime.of(2026, 8, 11, 10, 0), LocalDateTime.of(2026, 8, 11, 11, 0));
    }

    @Test
    void update_shouldReturn200() throws Exception {
        when(contentService.update(any(), anyString())).thenReturn(contentResult("content-1", "更新后标题"));
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("type", "ARTICLE", "title", "更新后标题", "bodyFormat", "MARKDOWN", "body", "正文",
                        "changeNote", "修订"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(put("/api/contents/content-1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("content-1"))
                .andExpect(jsonPath("$.title").value("更新后标题"));
    }

    @Test
    void findById_shouldReturn200() throws Exception {
        when(contentService.findById(anyString(), anyString())).thenReturn(contentResult("content-1", "标题"));

        TestIo.input("id", "content-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/contents/content-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("content-1")).andExpect(jsonPath("$.title").value("标题"));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        when(contentService.findById(anyString(), anyString())).thenReturn(contentResult("content-1", "标题"));

        TestIo.input("id", "content-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/contents/content-1")).andExpect(status().isNoContent());
    }

    @Test
    void publish_shouldReturn200() throws Exception {
        when(contentService.publish(anyString(), anyString())).thenReturn(contentResult("content-1", "标题"));

        TestIo.input("id", "content-1");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/contents/content-1/publish")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("content-1"));
    }

    @Test
    void unpublish_shouldReturn200() throws Exception {
        when(contentService.unpublish(anyString(), anyString())).thenReturn(contentResult("content-1", "标题"));

        TestIo.input("id", "content-1");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/contents/content-1/unpublish")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("content-1"));
    }

    @Test
    void archive_shouldReturn200() throws Exception {
        when(contentService.archive(anyString(), anyString())).thenReturn(contentResult("content-1", "标题"));

        TestIo.input("id", "content-1");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/contents/content-1/archive")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("content-1"));
    }

    @Test
    void unarchive_shouldReturn200() throws Exception {
        when(contentService.unarchive(anyString(), anyString())).thenReturn(contentResult("content-1", "标题"));

        TestIo.input("id", "content-1");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/contents/content-1/unarchive")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("content-1"));
    }

    @Test
    void listAttachments_shouldReturn200() throws Exception {
        when(contentService.listAttachments(anyString(), anyString()))
                .thenReturn(List.of(new AttachmentAppDto("att-1", "content-1", "demo.txt", "text/plain", 4L, "OTHER",
                        "https://storage.local/demo.txt", false, null, null)));

        TestIo.input("id", "content-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/contents/content-1/attachments")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("att-1")).andExpect(jsonPath("$[0].fileName").value("demo.txt"));
    }

    @Test
    void getAttachmentUrl_shouldReturn200() throws Exception {
        when(contentService.getAttachmentUrl(anyString(), anyString(), anyString())).thenReturn(
                "/api/contents/content-1/attachments/att-1/raw");

        TestIo.input("id", "content-1");
        TestIo.input("attachmentId", "att-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/contents/content-1/attachments/att-1/url")).andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/api/contents/content-1/attachments/att-1/raw"));
    }

    @Test
    void readAttachment_shouldReturn200() throws Exception {
        AttachmentViewStreamAppDto stream = new AttachmentViewStreamAppDto(
                new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)), "demo.txt", "text/plain", 5L);
        when(contentService.getAttachmentViewStreamAppDto(anyString(), anyString(), anyString())).thenReturn(stream);

        TestIo.input("id", "content-1");
        TestIo.input("attachmentId", "att-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/contents/content-1/attachments/att-1/raw")).andExpect(status().isOk());
    }

    @Test
    void deleteAttachment_shouldReturn204() throws Exception {
        TestIo.input("id", "content-1");
        TestIo.input("attachmentId", "att-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/contents/content-1/attachments/att-1")).andExpect(status().isNoContent());
    }

    @Test
    void archiveAttachment_shouldReturn204() throws Exception {
        TestIo.input("id", "content-1");
        TestIo.input("attachmentId", "att-1");
        TestIo.output("status", 204);
        mockMvc.perform(post("/api/contents/content-1/attachments/att-1/archive")).andExpect(status().isNoContent());
    }

    @Test
    void restoreAttachment_shouldReturn204() throws Exception {
        TestIo.input("id", "content-1");
        TestIo.input("attachmentId", "att-1");
        TestIo.output("status", 204);
        mockMvc.perform(post("/api/contents/content-1/attachments/att-1/restore")).andExpect(status().isNoContent());
    }

    @Test
    void purgeAttachment_shouldReturn204() throws Exception {
        TestIo.input("id", "content-1");
        TestIo.input("attachmentId", "att-1");
        TestIo.output("status", 204);
        mockMvc.perform(delete("/api/contents/content-1/attachments/att-1/purge")).andExpect(status().isNoContent());
    }

    @Test
    void listRevisions_shouldReturn200() throws Exception {
        RevisionAppDto revision = new RevisionAppDto(1, "标题", "摘要", "正文", "变更说明", "user-1",
                LocalDateTime.of(2026, 8, 11, 10, 0));
        when(contentService.listRevisions(anyString(), anyString())).thenReturn(List.of(revision));

        TestIo.input("id", "content-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/contents/content-1/revisions")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].revNo").value(1)).andExpect(jsonPath("$[0].title").value("标题"));
    }

    @Test
    void getRevision_shouldReturn200() throws Exception {
        RevisionAppDto revision = new RevisionAppDto(1, "标题", "摘要", "正文", "变更说明", "user-1",
                LocalDateTime.of(2026, 8, 11, 10, 0));
        when(contentService.getRevision(anyString(), anyInt(), anyString())).thenReturn(revision);

        TestIo.input("id", "content-1");
        TestIo.input("revNo", 1);
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/contents/content-1/revisions/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.revNo").value(1));
    }

    @Test
    void revert_shouldReturn200() throws Exception {
        when(contentService.revert(anyString(), anyInt(), anyString())).thenReturn(contentResult("content-1", "标题"));

        TestIo.input("id", "content-1");
        TestIo.input("revNo", 1);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/contents/content-1/revisions/1/revert")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("content-1"));
    }

    @Test
    void reindex_shouldReturn200() throws Exception {
        when(contentService.reindexAll(anyString())).thenReturn(5);

        TestIo.input("operatorId", "user-1");
        TestIo.output("status", 200);
        TestIo.output("indexed", 5);
        mockMvc.perform(post("/api/contents/reindex")).andExpect(status().isOk())
                .andExpect(jsonPath("$.indexed").value(5));
    }

    @Test
    void createShare_shouldReturn200() throws Exception {
        when(contentService.createShare(anyString(), anyString())).thenReturn(new ShareAppDto("token-1", "content-1",
                LocalDateTime.of(2026, 8, 18, 20, 0), "/api/public/share/token-1"));

        TestIo.input("contentId", "content-1");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/contents/content-1/shares")).andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-1"));
    }

    @Test
    void listAllAttachments_shouldReturnPagedResult() throws Exception {
        when(contentService.listAttachments(anyInt(), anyInt(), any(), any(), any(), any(), anyBoolean(), any()))
                .thenReturn(
                new PageResult<>(List.of(new AttachmentAppDto("att-1", "content-1", "demo.txt", "text/plain", 4L,
                        "OTHER", "https://storage.local/demo.txt", false, null, null, LocalDateTime.now(), "标题一")),
                        1, 1, 20));

        TestIo.input("page", 1);
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/admin/contents/attachments")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id").value("att-1"))
                .andExpect(jsonPath("$.records[0].contentTitle").value("标题一"));
    }

    @Test
    void purgeArchivedAttachments_shouldReturnPurgedCount() throws Exception {
        when(contentService.purgeArchivedAttachments()).thenReturn(3);

        TestIo.input("action", "purgeArchivedAttachments");
        TestIo.output("status", 200);
        TestIo.output("count", 3);
        mockMvc.perform(post("/api/admin/contents/attachments/purge")).andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3));
    }
}
