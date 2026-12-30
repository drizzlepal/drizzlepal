package com.drizzlepal.domains.canvas.infrastructure.controller;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.converter.ByteArrayHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.canvas.application.dto.CanvasAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetAppDto;
import com.drizzlepal.domains.canvas.application.dto.CanvasAssetViewStreamAppDto;
import com.drizzlepal.domains.canvas.application.service.CanvasAppService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 共享画布控制器单测：内容查看/写入、图片上传与读取，均不鉴权。 */
class CanvasInfraControllerTest {

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private CanvasAppService canvasService;

    private CanvasInfraController controller;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        canvasService = mock(CanvasAppService.class);
        controller = new CanvasInfraController(canvasService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper),
                        new ByteArrayHttpMessageConverter())
                .build();
    }

    @Test
    void get_shouldReturnSharedCanvasContent() throws Exception {
        when(canvasService.get()).thenReturn(
                new CanvasAppDto("shared", "{\"items\":[]}", 2L, LocalDateTime.of(2026, 1, 1, 10, 0),
                        LocalDateTime.of(2026, 1, 2, 10, 0)));

        TestIo.input("path", "/api/canvases/shared");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/canvases/shared")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("shared"))
                .andExpect(jsonPath("$.sceneJson").value("{\"items\":[]}"))
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.createdAt").exists()).andExpect(jsonPath("$.updatedAt").exists());
    }

    @Test
    void save_shouldWriteSharedCanvasContent() throws Exception {
        when(canvasService.save(any())).thenReturn(
                new CanvasAppDto("shared", "{\"items\":[{\"kind\":\"text\"}]}", 2L,
                        LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 2, 10, 0)));
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("sceneJson", "{\"items\":[{\"kind\":\"text\"}]}", "expectedVersion", 1));

        TestIo.input("body", body);
        TestIo.output("status", 200);
        mockMvc.perform(put("/api/canvases/shared").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sceneJson").value("{\"items\":[{\"kind\":\"text\"}]}"))
                .andExpect(jsonPath("$.version").value(2));
        verify(canvasService).save(any());
    }

    @Test
    void uploadAsset_shouldReturnAssetInfo() throws Exception {
        when(canvasService.uploadAsset(eq("a.png"), eq("image/png"), eq(3L), any()))
                .thenReturn(new CanvasAssetAppDto("asset-1", "a.png", "image/png", 3L,
                        "/api/canvases/assets/asset-1/raw"));
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[] { 1, 2, 3 });

        TestIo.input("fileName", "a.png");
        TestIo.output("status", 200);
        mockMvc.perform(multipart(HttpMethod.POST, "/api/canvases/assets").file(file))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("asset-1"))
                .andExpect(jsonPath("$.fileName").value("a.png"))
                .andExpect(jsonPath("$.mimeType").value("image/png"))
                .andExpect(jsonPath("$.sizeBytes").value(3))
                .andExpect(jsonPath("$.url").value("/api/canvases/assets/asset-1/raw"));
    }

    @Test
    void uploadAsset_ioFailure_shouldWrapException() throws Exception {
        MultipartFile broken = mock(MultipartFile.class);
        when(broken.getInputStream()).thenThrow(new IOException("boom"));

        TestIo.input("file", "broken");
        RuntimeException ex = assertThrows(RuntimeException.class, () -> controller.uploadAsset(broken));
        TestIo.output("message", ex.getMessage());
        assertEquals("读取上传画布图片失败", ex.getMessage());
    }

    @Test
    void readAsset_shouldStreamBytes() throws Exception {
        when(canvasService.openAsset("asset-1")).thenReturn(new CanvasAssetViewStreamAppDto(
                new ByteArrayInputStream(new byte[] { 1, 2 }), "image/png", "a\".png", 2L));

        TestIo.input("assetId", "asset-1");
        TestIo.output("status", 200);
        mockMvc.perform(get("/api/canvases/assets/asset-1/raw")).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition", "inline; filename=\"a'.png\""))
                .andExpect(header().string("Content-Length", "2"))
                .andExpect(content().bytes(new byte[] { 1, 2 }));
    }

    @Test
    void readAsset_ioFailure_shouldWrapException() {
        when(canvasService.openAsset("asset-1")).thenReturn(new CanvasAssetViewStreamAppDto(new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("boom");
            }
        }, "image/png", "a.png", 2L));

        TestIo.input("assetId", "asset-1");
        RuntimeException ex = assertThrows(RuntimeException.class, () -> controller.readAsset("asset-1"));
        TestIo.output("message", ex.getMessage());
        assertEquals("读取画布图片失败 assetId=asset-1", ex.getMessage());
    }

}
