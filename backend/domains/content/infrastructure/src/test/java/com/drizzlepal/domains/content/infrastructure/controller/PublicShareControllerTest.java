package com.drizzlepal.domains.content.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.content.application.dto.AttachmentAppDto;
import com.drizzlepal.domains.content.application.dto.ContentAppDto;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PublicShareInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class PublicShareControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContentAppService contentService;

    /** 同扫描包内的 ContentInfraController / AdminContentAttachmentInfraController 依赖 TokenContextProvider。 */
    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    private ContentAppDto contentResult(String id, String title) {
        return new ContentAppDto(id, "user-1", "ARTICLE", title, "摘要", "MARKDOWN", "正文", "PUBLISHED", "PUBLIC", null,
                0, List.of(new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签")),
                List.of(), null, "user-1", "user-1", LocalDateTime.of(2026, 8, 11, 10, 0),
                LocalDateTime.of(2026, 8, 11, 11, 0));
    }

    @Test
    void getSharedContent_shouldReturnPublishedContent() throws Exception {
        when(contentService.getSharedContent("token-1")).thenReturn(contentResult("content-1", "公开标题"));

        TestIo.input("token", "token-1");
        TestIo.output("status", 200);
        TestIo.output("id", "content-1");
        mockMvc.perform(get("/api/public/share/token-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("content-1")).andExpect(jsonPath("$.title").value("公开标题"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.visibility").value("PUBLIC"));
    }

    @Test
    void getSharedContent_shouldReturnAttachments() throws Exception {
        ContentAppDto content = new ContentAppDto("content-2", "user-1", "ARTICLE", "带附件标题", "摘要", "MARKDOWN", "正文",
                "PUBLISHED", "PUBLIC", null, 0, List.of(),
                List.of(new AttachmentAppDto("att-1", "content-2", "demo.txt", "text/plain", 4, "OTHER",
                        "https://storage.local/demo.txt", false, null, null)),
                null, "user-1", "user-1", LocalDateTime.of(2026, 8, 11, 10, 0), LocalDateTime.of(2026, 8, 11, 11, 0));
        when(contentService.getSharedContent("token-2")).thenReturn(content);

        TestIo.input("token", "token-2");
        TestIo.output("status", 200);
        TestIo.output("attachmentCount", 1);
        mockMvc.perform(get("/api/public/share/token-2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("content-2"))
                .andExpect(jsonPath("$.attachments[0].id").value("att-1"))
                .andExpect(jsonPath("$.attachments[0].fileName").value("demo.txt"))
                .andExpect(jsonPath("$.attachments[0].contentTitle").doesNotExist());
    }

}
