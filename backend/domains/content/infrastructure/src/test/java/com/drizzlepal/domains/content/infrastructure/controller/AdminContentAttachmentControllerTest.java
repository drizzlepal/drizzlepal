package com.drizzlepal.domains.content.infrastructure.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.application.dto.AttachmentAppDto;
import com.drizzlepal.domains.content.application.service.ContentAppService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminContentAttachmentInfraController.class)
@ContextConfiguration(classes = TestWebMvcApplication.class)
class AdminContentAttachmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContentAppService contentService;

    @MockitoBean
    private TokenContextProvider tokenContextProvider;

    @Test
    void listAttachments_shouldReturnPagedAttachments() throws Exception {
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(contentService.listAttachments(anyInt(), anyInt(), isNull(), isNull(), isNull(), isNull(), anyBoolean(),
                eq("user-1")))
                .thenReturn(new PageResult<>(List.of(new AttachmentAppDto("att-1", "content-1", "demo.txt",
                        "text/plain", 4, "OTHER", "https://storage.local/demo.txt", false, null, null,
                        LocalDateTime.of(2026, 8, 11, 10, 0), "标题一")), 1, 1, 20));

        TestIo.input("page", 1);
        TestIo.output("status", 200);
        TestIo.output("total", 1);
        mockMvc.perform(get("/api/admin/contents/attachments")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.records[0].id").value("att-1"))
                .andExpect(jsonPath("$.records[0].fileName").value("demo.txt"))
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
