package com.drizzlepal.domains.content.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.application.dto.AttachmentAppDto;
import com.drizzlepal.domains.content.application.dto.ContentAppDto;
import com.drizzlepal.domains.content.application.dto.ShareAppDto;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ContentControllerTest {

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
                        new PublicShareInfraController(contentService))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper)).build();
    }

    @Test
    void create_shouldReturn200() throws Exception {
        when(contentService.create(any(), anyString())).thenReturn(contentResult("content-1", "标题"));
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("type", "ARTICLE", "title", "标题", "bodyFormat", "MARKDOWN", "body", "正文"));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/contents").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("content-1"))
                .andExpect(jsonPath("$.title").value("标题"));
    }

    @Test
    void create_shouldPassIdempotencyKey() throws Exception {
        when(contentService.create(any(), anyString())).thenReturn(contentResult("content-1", "标题"));
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("type", "ARTICLE", "title", "标题", "bodyFormat", "MARKDOWN", "body", "正文"));

        TestIo.input("idempotencyKey", "idem-key-1");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/contents").header("Idempotency-Key", "idem-key-1")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        org.mockito.Mockito.verify(contentService).create(
                org.mockito.ArgumentMatchers.argThat(cmd -> "idem-key-1".equals(cmd.getIdempotencyKey())),
                org.mockito.ArgumentMatchers.eq("user-1"));
    }

    @Test
    void page_shouldReturnPagedResult() throws Exception {
        when(contentService.page(anyInt(), anyInt(), any(), any(), any(), anyString()))
                .thenReturn(new PageResult<>(List.of(contentResult("content-1", "标题")), 1, 1, 20));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/contents").param("tagIds", "tag-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id").value("content-1"));
    }

    @Test
    void search_shouldReturnHighlight() throws Exception {
        when(contentService.search(anyInt(), anyInt(), any(), any(), any(), anyString())).thenReturn(
                new PageResult<>(List.of(contentResultWithHighlight("content-1", "标题", "<em>标题</em>")), 1, 1, 20));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/contents").param("search", "true").param("keyword", "标题")).andExpect(status().isOk())
                .andExpect(jsonPath("$.records[0].highlight.title").value("<em>标题</em>"));
    }

    @Test
    void addAttachment_shouldReturn200() throws Exception {
        when(contentService.addAttachment(anyString(), anyString(), anyString(), anyString(), anyLong(), any()))
                .thenReturn(new AttachmentAppDto("att-1", "content-1", "demo.txt", "text/plain", 4, "OTHER",
                        "https://storage.local/demo.txt", false, null, null));
        MockMultipartFile file = new MockMultipartFile("file", "demo.txt", "text/plain", "demo".getBytes());

        TestIo.input("fileName", "demo.txt");
        TestIo.output("status", 200);
        mockMvc.perform(multipart("/api/contents/content-1/attachments").file(file)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("att-1")).andExpect(jsonPath("$.fileName").value("demo.txt"));
    }

    @Test
    void getSharedContent_shouldReturn200() throws Exception {
        when(contentService.getSharedContent(anyString())).thenReturn(contentResult("content-1", "公开标题"));

        TestIo.input("token", "share-token");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/public/share/share-token")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("content-1")).andExpect(jsonPath("$.title").value("公开标题"));
    }

    @Test
    void getTagTree_shouldReturnTagCategoryTree() throws Exception {
        when(contentService.getTagTree())
                .thenReturn(List.of(new TagCategoryNodeDomainValueObj("cat-1", "类别", null, 1, "desc", List.of(),
                        List.of(new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签")))));

        TestIo.output("status", 200);
        mockMvc.perform(get("/api/contents/tags/tree")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("cat-1")).andExpect(jsonPath("$[0].tags[0].name").value("工作"))
                .andExpect(jsonPath("$[0].tags[0].description").value("工作类标签"));
    }

    @Test
    void createShare_shouldReturn200() throws Exception {
        when(contentService.createShare(anyString(), anyString())).thenReturn(new ShareAppDto("token-1", "content-1",
                LocalDateTime.of(2026, 8, 11, 20, 0), "/api/public/share/token-1"));

        TestIo.input("contentId", "content-1");
        TestIo.output("status", 200);
        mockMvc.perform(post("/api/contents/content-1/shares")).andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-1"))
                .andExpect(jsonPath("$.shareUrl").value("/api/public/share/token-1"));
    }

    private ContentAppDto contentResult(String id, String title) {
        return new ContentAppDto(id, "user-1", "ARTICLE", title, "摘要", "MARKDOWN", "正文", "PUBLISHED", "PUBLIC", null, 0,
                List.of(new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", null)), List.of(), null,
                "user-1", "user-1", LocalDateTime.of(2026, 8, 11, 10, 0), LocalDateTime.of(2026, 8, 11, 11, 0));
    }

    private ContentAppDto contentResultWithHighlight(String id, String title, String highlightTitle) {
        return new ContentAppDto(id, "user-1", "ARTICLE", title, "摘要", "MARKDOWN", "正文", "PUBLISHED", "PUBLIC", null, 0,
                List.of(new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", null)), List.of(),
                new com.drizzlepal.domains.content.application.dto.ContentHighlightAppDto(highlightTitle, null, null,
                        null),
                "user-1", "user-1", LocalDateTime.of(2026, 8, 11, 10, 0), LocalDateTime.of(2026, 8, 11, 11, 0));
    }

}
